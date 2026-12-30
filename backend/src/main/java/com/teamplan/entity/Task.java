package com.teamplan.entity;

import java.time.Instant;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 업무 (erd 2.10 tasks) */
@Getter
@NoArgsConstructor
public class Task {

    private Long id;
    private Long projectId;
    private String title;
    private String description;
    private Long createdBy;
    private Long assigneeId;       // null이면 담당자 미정
    private LocalDate dueDate;
    private TaskSize size;
    private TaskStatus status;
    private Long reviewerId;
    private Long completedBy;
    private Instant completedAt;
    private FeedbackType feedbackType;
    private String feedbackReason;
    private Long feedbackBy;
    private Instant feedbackAt;
    private Instant createdAt;
    private Instant updatedAt;
    private Long version;

    /** 새 업무 (TASK-1). 상태는 TODO, 담당자·마감일·크기는 비어 있다 */
    public Task(Long projectId, String title, Long createdBy, Instant createdAt) {
        this.projectId = projectId;
        this.title = title;
        this.createdBy = createdBy;
        this.status = TaskStatus.TODO;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.version = 0L;
    }

    /** 가상 데이터용. 진행 중이거나 완료한 업무를 만든다 */
    public Task(Long projectId, String title, String description, Long createdBy,
                Long assigneeId, LocalDate dueDate, TaskSize size, TaskStatus status,
                Long reviewerId, Long completedBy, Instant completedAt,
                FeedbackType feedbackType, String feedbackReason, Long feedbackBy, Instant feedbackAt,
                Instant createdAt) {
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;
        this.assigneeId = assigneeId;
        this.dueDate = dueDate;
        this.size = size;
        this.status = status;
        this.reviewerId = reviewerId;
        this.completedBy = completedBy;
        this.completedAt = completedAt;
        this.feedbackType = feedbackType;
        this.feedbackReason = feedbackReason;
        this.feedbackBy = feedbackBy;
        this.feedbackAt = feedbackAt;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.version = 0L;
    }

    /** 저장소가 저장할 때 ID를 붙인다. DB를 연결하면 자동 증가 PK로 바뀐다 */
    public void assignId(Long id) {
        this.id = id;
    }
}
