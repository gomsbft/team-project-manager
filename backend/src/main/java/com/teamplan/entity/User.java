package com.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 계정 (erd 2.1 users) */
@Getter
@NoArgsConstructor
public class User {

    private Long id;
    private String email;            // 소문자로 저장. 탈퇴하면 null
    private String passwordHash;     // BCrypt. 응답과 로그에 넣지 않는다
    private String name;             // 탈퇴하면 null
    private UserRole role;
    private Instant emailVerifiedAt; // null이면 메일 인증 전
    private int failedLoginCount;
    private Instant lockedAt;        // null이 아니면 로그인 잠김
    private Instant withdrawnAt;
    private Instant createdAt;

    /** 가입 (AUTH-1). 권한은 USER, 메일 인증 전 상태로 만든다 */
    public User(String email, String passwordHash, String name, Instant createdAt) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = UserRole.USER;
        this.failedLoginCount = 0;
        this.createdAt = createdAt;
    }

    /** 가상 데이터용. ID와 인증·탈퇴 상태를 정해서 만든다 */
    public User(Long id, String email, String passwordHash, String name,
                Instant emailVerifiedAt, Instant withdrawnAt, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = UserRole.USER;
        this.emailVerifiedAt = emailVerifiedAt;
        this.failedLoginCount = 0;
        this.withdrawnAt = withdrawnAt;
        this.createdAt = createdAt;
    }

    /** 저장소가 저장할 때 ID를 붙인다. DB를 연결하면 자동 증가 PK로 바뀐다 */
    public void assignId(Long id) {
        this.id = id;
    }

    /** 로그인 실패를 1 늘리고, maxFailures에 닿으면 잠근다 (AUTH-4) */
    public void recordLoginFailure(int maxFailures, Instant now) {
        this.failedLoginCount = this.failedLoginCount + 1;
        if (this.failedLoginCount >= maxFailures) {
            this.lockedAt = now;
        }
    }

    /** 로그인에 성공하면 실패 기록을 지운다 */
    public void resetLoginFailures() {
        this.failedLoginCount = 0;
    }
}
