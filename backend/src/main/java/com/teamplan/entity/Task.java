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

    /** TASK-6 시작: 할 일 → 진행 중 */
    public void start(Instant now) {
        this.status = TaskStatus.IN_PROGRESS;
        markChanged(now);
    }

    /** TASK-7 검토 요청: 진행 중 → 검토 중 */
    public void requestReview(Long reviewerId, Instant now) {
        this.status = TaskStatus.IN_REVIEW;
        this.reviewerId = reviewerId;
        markChanged(now);
    }

    /** TASK-8 검토 요청 취소: 검토 중 → 진행 중. 검토자를 비운다 */
    public void cancelReview(Instant now) {
        this.status = TaskStatus.IN_PROGRESS;
        this.reviewerId = null;
        markChanged(now);
    }

    /** TASK-9 완료: 완료한 사람과 시각을 남기고 검토자를 비운다 */
    public void complete(Long completedBy, Instant now) {
        this.status = TaskStatus.DONE;
        this.completedBy = completedBy;
        this.completedAt = now;
        this.reviewerId = null;
        markChanged(now);
    }

    /** TASK-10 수정 요청: 검토 중 → 진행 중. 검토자를 비우고 이유를 남긴다 */
    public void requestChanges(String reason, Long requestedBy, Instant now) {
        this.status = TaskStatus.IN_PROGRESS;
        this.reviewerId = null;
        recordFeedback(FeedbackType.CHANGES, reason, requestedBy, now);
        markChanged(now);
    }

    /** TASK-11 완료 되돌리기: 담당자가 아직 참여자면 진행 중으로 */
    public void reopen(String reason, Long reopenedBy, Instant now) {
        this.status = TaskStatus.IN_PROGRESS;
        clearCompletion();
        recordFeedback(FeedbackType.REOPEN, reason, reopenedBy, now);
        markChanged(now);
    }

    /** TASK-11 완료 되돌리기: 담당자가 나갔거나 제외됐으면 담당자·마감일·크기를 비운 할 일로 (P24, P33) */
    public void reopenWithoutAssignee(String reason, Long reopenedBy, Instant now) {
        this.status = TaskStatus.TODO;
        this.assigneeId = null;
        this.dueDate = null;
        this.size = null;
        clearCompletion();
        recordFeedback(FeedbackType.REOPEN, reason, reopenedBy, now);
        markChanged(now);
    }

    private void clearCompletion() {
        this.completedBy = null;
        this.completedAt = null;
    }

    private void recordFeedback(FeedbackType type, String reason, Long by, Instant at) {
        this.feedbackType = type;
        this.feedbackReason = reason;
        this.feedbackBy = by;
        this.feedbackAt = at;
    }

    /** 바뀔 때마다 버전을 올린다. DB를 연결하면 @Version이 맡는다 (api-spec 2.3) */
    private void markChanged(Instant now) {
        this.updatedAt = now;
        this.version = this.version + 1;
    }
}
