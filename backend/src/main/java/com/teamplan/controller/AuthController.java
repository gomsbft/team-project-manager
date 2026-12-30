package com.teamplan.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.teamplan.dto.AuthResponse;
import com.teamplan.dto.LoginRequest;
import com.teamplan.dto.MeResponse;
import com.teamplan.dto.SignupRequest;
import com.teamplan.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** AUTH-1 가입 (로그인 없이 호출) */
    @PostMapping("/api/auth/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        AuthResponse response = authService.signup(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /** AUTH-4 로그인 (로그인 없이 호출) */
    @PostMapping("/api/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** AUTH-8 내 정보 (로그인 필요, 메일 인증 전도 가능) */
    @GetMapping("/api/me")
    public ResponseEntity<MeResponse> getMe(@AuthenticationPrincipal Jwt jwt) {
        MeResponse response = authService.getMe(jwt);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
