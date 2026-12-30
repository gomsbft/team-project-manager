package com.teamplan.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 팀 (erd 2.4 teams). 등록과 목록 조회에 필요한 컬럼만 둔다 */
@Getter
@NoArgsConstructor
public class Team {

    private Long id;
    private String name;
    private Long leaderId;

    public Team(Long id, String name, Long leaderId) {
        this.id = id;
        this.name = name;
        this.leaderId = leaderId;
    }
}
