package com.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 프로젝트 참여자 (erd 2.8 project_participants). removedAt이 null이면 현재 참여자다 */
@Getter
@NoArgsConstructor
public class ProjectParticipant {

    private Long id;
    private Long projectId;
    private Long userId;
    private Instant addedAt;
    private Instant removedAt;

    public ProjectParticipant(Long id, Long projectId, Long userId, Instant addedAt, Instant removedAt) {
        this.id = id;
        this.projectId = projectId;
        this.userId = userId;
        this.addedAt = addedAt;
        this.removedAt = removedAt;
    }
}
