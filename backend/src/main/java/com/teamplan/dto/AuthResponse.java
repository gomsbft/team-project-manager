package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** AUTH-1 가입, AUTH-4 로그인 응답. 화면은 accessToken을 Authorization: Bearer 헤더에 담아 보낸다 */
@Getter
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;
    private String tokenType;    // Bearer
    private long expiresIn;      // 초
    private MeResponse user;
}
