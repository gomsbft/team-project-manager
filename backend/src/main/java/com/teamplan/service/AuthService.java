package com.teamplan.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.teamplan.dto.AuthResponse;
import com.teamplan.dto.FieldErrorResponse;
import com.teamplan.dto.LoginRequest;
import com.teamplan.dto.MeResponse;
import com.teamplan.dto.SignupRequest;
import com.teamplan.entity.User;
import com.teamplan.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_LOGIN_FAILURES = 5;
    private static final int PASSWORD_MAX_BYTES = 72;   // BCrypt 한계 (api-spec 2.7)
    private static final String TOKEN_TYPE = "Bearer";

    private static final String MESSAGE_DUPLICATE_EMAIL = "이미 가입한 이메일이에요. 로그인해 주세요";
    private static final String MESSAGE_INVALID_CREDENTIALS = "이메일 또는 비밀번호를 확인해 주세요";
    private static final String MESSAGE_LOGIN_LOCKED = "로그인에 여러 번 실패했어요. 비밀번호를 재설정해 주세요";
    private static final String MESSAGE_UNAUTHENTICATED = "로그인이 필요해요";
    private static final String MESSAGE_EMAIL_NOT_VERIFIED = "메일 인증을 마쳐 주세요";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    @Value("${teamplan.jwt.issuer}")
    private String jwtIssuer;

    @Value("${teamplan.jwt.access-token-minutes}")
    private long accessTokenMinutes;

    /** 없는 이메일로 로그인할 때도 같은 시간이 걸리도록 비교에 쓰는 해시 */
    private String dummyPasswordHash;

    /** AUTH-1 가입. 권한은 항상 USER이고 메일 인증 전 상태로 만든다 */
    public synchronized AuthResponse signup(SignupRequest request) {
        String email = normalizeEmail(request.getEmail());
        String name = request.getName().trim();

        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            List<FieldErrorResponse> fields = new ArrayList<>();
            fields.add(new FieldErrorResponse("password", "비밀번호가 너무 길어요"));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION", "입력한 내용을 확인해 주세요", fields, null);
        }
        if (userRepository.existsByEmail(email)) {
            List<FieldErrorResponse> fields = new ArrayList<>();
            fields.add(new FieldErrorResponse("email", MESSAGE_DUPLICATE_EMAIL));
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", MESSAGE_DUPLICATE_EMAIL, fields, null);
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());
        User user = userRepository.save(new User(email, passwordHash, name, Instant.now()));
        return makeAuthResponse(user);
    }

    /** AUTH-4 로그인. 5번 연속 실패하면 잠근다. 메일 인증 전 계정도 로그인은 된다 */
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        String password = request.getPassword();
        boolean passwordTooLong = password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES;

        Optional<User> found = userRepository.findByEmail(email);
        if (found.isEmpty()) {
            if (!passwordTooLong) {
                passwordEncoder.matches(password, getDummyPasswordHash());   // 가입 여부가 응답 시간으로 드러나지 않게 한다
            }
            throw invalidCredentials(null);
        }

        User user = found.get();
        synchronized (user) {
            if (user.getLockedAt() != null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "LOGIN_LOCKED", MESSAGE_LOGIN_LOCKED, null, null);
            }

            boolean matched = !passwordTooLong && passwordEncoder.matches(password, user.getPasswordHash());
            if (!matched) {
                user.recordLoginFailure(MAX_LOGIN_FAILURES, Instant.now());
                if (user.getLockedAt() != null) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "LOGIN_LOCKED", MESSAGE_LOGIN_LOCKED, null, null);
                }
                Integer remainingAttempts = null;
                if (user.getFailedLoginCount() == MAX_LOGIN_FAILURES - 1) {
                    remainingAttempts = 1;
                }
                throw invalidCredentials(remainingAttempts);
            }

            user.resetLoginFailures();
        }
        return makeAuthResponse(user);
    }

    /** AUTH-8 내 정보. 메일 인증 전에도 볼 수 있다 */
    public MeResponse getMe(Jwt jwt) {
        return toMeResponse(findUsableUser(jwt));
    }

    /**
     * 검증된 JWT의 sub로 회원을 찾아, 업무 API 같은 "인증 완료" API를 쓸 수 있는 사용자 ID를 돌려준다.
     * 메일 인증 전이면 403 EMAIL_NOT_VERIFIED (api-spec 2.2).
     */
    public Long getVerifiedUserId(Jwt jwt) {
        User user = findUsableUser(jwt);
        if (user.getEmailVerifiedAt() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", MESSAGE_EMAIL_NOT_VERIFIED, null, null);
        }
        return user.getId();
    }

    /** 서명·issuer·만료가 검증된 토큰이어도 회원이 없거나 탈퇴·잠금 상태면 401 */
    private User findUsableUser(Jwt jwt) {
        Long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw unauthenticated();
        }

        Optional<User> found = userRepository.findById(userId);
        if (found.isEmpty()) {
            throw unauthenticated();
        }
        User user = found.get();
        if (user.getWithdrawnAt() != null || user.getLockedAt() != null) {
            throw unauthenticated();
        }
        return user;
    }

    private AuthResponse makeAuthResponse(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(accessTokenMinutes));

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtIssuer)
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new AuthResponse(accessToken, TOKEN_TYPE, accessTokenMinutes * 60, toMeResponse(user));
    }

    private MeResponse toMeResponse(User user) {
        return new MeResponse(user.getId(), user.getEmail(), user.getName(),
                user.getEmailVerifiedAt() != null, user.getRole().name());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private synchronized String getDummyPasswordHash() {
        if (dummyPasswordHash == null) {
            dummyPasswordHash = passwordEncoder.encode("timing-dummy-password-1");
        }
        return dummyPasswordHash;
    }

    private ApiException invalidCredentials(Integer remainingAttempts) {
        Map<String, Object> details = null;
        if (remainingAttempts != null) {
            details = new HashMap<>();
            details.put("remainingAttempts", remainingAttempts);
        }
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", MESSAGE_INVALID_CREDENTIALS, null, details);
    }

    private ApiException unauthenticated() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", MESSAGE_UNAUTHENTICATED, null, null);
    }
}
