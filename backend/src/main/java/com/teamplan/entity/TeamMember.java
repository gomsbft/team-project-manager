package com.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 팀 소속 (erd 2.5 team_members). leftAt이 null이면 현재 팀원이다 */
@Getter
@NoArgsConstructor
public class TeamMember {

    private Long id;
    private Long teamId;
    private Long userId;
    private Instant joinedAt;
    private Instant leftAt;

    public TeamMember(Long id, Long teamId, Long userId, Instant joinedAt, Instant leftAt) {
        this.id = id;
        this.teamId = teamId;
        this.userId = userId;
        this.joinedAt = joinedAt;
        this.leftAt = leftAt;
    }
}
