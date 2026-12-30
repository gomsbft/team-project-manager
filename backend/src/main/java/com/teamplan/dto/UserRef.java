package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 화면에 보일 사람 (api-spec 2.5 UserRef) */
@Getter
@AllArgsConstructor
public class UserRef {

    private Long id;
    private String name;    // 탈퇴한 사용자는 null
    private String state;   // ACTIVE, LEFT_TEAM, REMOVED_PARTICIPANT, WITHDRAWN
}
