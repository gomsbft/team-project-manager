package com.teamplan.entity;

/** 계정 권한 (erd 2.1 users.role). 가입하면 항상 USER이고, ADMIN은 DB에서 직접 지정한다 */
public enum UserRole {
    USER,
    ADMIN
}
