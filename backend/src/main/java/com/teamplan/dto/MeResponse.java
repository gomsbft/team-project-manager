package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 내 정보 (AUTH-8). 비밀번호 해시는 넣지 않는다 */
@Getter
@AllArgsConstructor
public class MeResponse {

    private Long id;
    private String email;
    private String name;
    private boolean emailVerified;
    private String role;
}
