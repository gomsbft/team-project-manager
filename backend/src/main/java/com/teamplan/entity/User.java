package com.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 계정 (erd 2.1 users). 등록과 목록 조회에 필요한 컬럼만 둔다 */
@Getter
@NoArgsConstructor
public class User {

    private Long id;
    private String email;        // 탈퇴하면 null
    private String name;         // 탈퇴하면 null
    private Instant withdrawnAt;

    public User(Long id, String email, String name, Instant withdrawnAt) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.withdrawnAt = withdrawnAt;
    }
}
