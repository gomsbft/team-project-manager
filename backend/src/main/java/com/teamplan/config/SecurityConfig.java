package com.teamplan.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 인증 설정 (architecture 3.3, 7.1).
 * Authorization: Bearer 헤더의 Access JWT(HS256)로 인증하는 Stateless API. 세션과 쿠키를 쓰지 않는다.
 */
@Configuration
public class SecurityConfig {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String UNAUTHENTICATED_BODY =
            "{\"code\":\"UNAUTHENTICATED\",\"message\":\"로그인이 필요해요\",\"fields\":null,\"details\":null}";

    @Value("${teamplan.jwt.secret}")
    private String jwtSecret;

    @Value("${teamplan.jwt.issuer}")
    private String jwtIssuer;

    @Value("${cors.allowed-origin}")
    private String allowedOrigin;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint unauthenticated = (request, response, exception) -> writeUnauthenticated(response);

        http
                // Bearer 헤더는 브라우저가 자동으로 보내지 않으므로 CSRF 공격이 성립하지 않는다
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(authorize -> authorize
                        // api-spec에서 인증 "없음"인 API 중 구현한 것만 연다
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(unauthenticated))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthenticated));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(makeSecretKey()));
    }

    /** 서명(HS256), issuer, 만료를 검증하고 sub·iat·exp가 빠진 토큰은 받지 않는다 */
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(makeSecretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(JwtValidators.createDefaultWithIssuer(jwtIssuer));
        validators.add(new JwtClaimValidator<Object>(JwtClaimNames.SUB, value -> value != null));
        validators.add(new JwtClaimValidator<Object>(JwtClaimNames.IAT, value -> value != null));
        validators.add(new JwtClaimValidator<Object>(JwtClaimNames.EXP, value -> value != null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }

    /** 현재 로컬 프론트엔드 주소에서 오는 요청과 필요한 헤더만 허용한다. 쿠키는 쓰지 않는다 */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    /** 로컬 설정의 Base64 서명 키. 32바이트보다 짧거나 Base64가 아니면 서버를 시작하지 않는다 (키 값은 오류에 넣지 않는다) */
    private SecretKey makeSecretKey() {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(jwtSecret.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("teamplan.jwt.secret은 Base64 값이어야 합니다");
        }
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("teamplan.jwt.secret은 Base64로 풀었을 때 32바이트 이상이어야 합니다");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    /** 토큰이 없거나 검증에 실패하면 api-spec 2.4 형식의 401 UNAUTHENTICATED */
    private void writeUnauthenticated(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(UNAUTHENTICATED_BODY);
    }
}
