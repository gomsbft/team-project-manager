package com.teamplan.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 프로젝트 (erd 2.7 projects). 등록과 목록 조회에 필요한 컬럼만 둔다 */
@Getter
@NoArgsConstructor
public class Project {

    private Long id;
    private Long teamId;
    private Long creatorId;
    private String name;
    private ProjectStatus status;
    private CloseType closeType;   // CLOSED일 때만 값이 있다

    public Project(Long id, Long teamId, Long creatorId, String name, ProjectStatus status, CloseType closeType) {
        this.id = id;
        this.teamId = teamId;
        this.creatorId = creatorId;
        this.name = name;
        this.status = status;
        this.closeType = closeType;
    }
}
