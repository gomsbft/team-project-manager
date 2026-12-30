package com.teamplan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.teamplan.dto.TaskDetailResponse;
import com.teamplan.dto.TaskReasonRequest;
import com.teamplan.dto.TaskReviewRequest;
import com.teamplan.dto.TaskVersionRequest;
import com.teamplan.entity.FeedbackType;
import com.teamplan.entity.Project;
import com.teamplan.entity.ProjectParticipant;
import com.teamplan.entity.ProjectStatus;
import com.teamplan.entity.Task;
import com.teamplan.entity.TaskSize;
import com.teamplan.entity.TaskStatus;
import com.teamplan.entity.User;
import com.teamplan.repository.ProjectParticipantRepository;
import com.teamplan.repository.ProjectRepository;
import com.teamplan.repository.TaskRepository;
import com.teamplan.repository.TeamMemberRepository;
import com.teamplan.repository.TeamRepository;
import com.teamplan.repository.UserRepository;

/**
 * TaskService 상태 변경 6개 메서드의 단위 테스트 (api-spec 9장 TASK-6~11, PRD 7.5, features P10·P24·P33).
 * 실제 TaskService를 부르고 Repository만 Mockito로 가상으로 만든다. Spring 컨텍스트와 DB는 쓰지 않는다.
 *
 * 공통 상황
 * - 팀 10, 프로젝트 100(진행 중, 만든 사람 서연 3)
 * - 현재 팀원이자 참여자: 지민 1, 민수 2, 서연 3, 도윤 4
 * - 하린 5: 팀을 나감. 6: 다른 팀 사람
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)   // 공통 준비를 모든 테스트가 다 쓰지는 않는다
class TaskServiceStatusChangeTest {

    private static final Long TEAM_ID = 10L;
    private static final Long PROJECT_ID = 100L;
    private static final Long TASK_ID = 1003L;

    private static final Long JIMIN = 1L;
    private static final Long MINSU = 2L;
    private static final Long SEOYEON = 3L;   // 프로젝트를 만든 사람
    private static final Long DOYUN = 4L;
    private static final Long HARIN = 5L;     // 팀을 나간 사람
    private static final Long OUTSIDER = 6L;  // 다른 팀 사람

    @Mock private UserRepository userRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private TeamMemberRepository teamMemberRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectParticipantRepository projectParticipantRepository;
    @Mock private TaskRepository taskRepository;

    @InjectMocks private TaskService taskService;

    private List<ProjectParticipant> currentParticipants;

    @BeforeEach
    void setUp() {
        Instant weekAgo = Instant.now().minusSeconds(7 * 24 * 3600);

        givenProject(ProjectStatus.ACTIVE);

        givenUser(JIMIN, "지민");
        givenUser(MINSU, "민수");
        givenUser(SEOYEON, "서연");
        givenUser(DOYUN, "도윤");
        givenUser(HARIN, "하린");

        currentParticipants = new ArrayList<>();
        for (Long userId : new Long[] {JIMIN, MINSU, SEOYEON, DOYUN}) {
            when(teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(TEAM_ID, userId)).thenReturn(true);
            when(projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNull(PROJECT_ID, userId)).thenReturn(true);
            currentParticipants.add(new ProjectParticipant(userId, PROJECT_ID, userId, weekAgo, null));
        }
        when(projectParticipantRepository.findByProjectIdAndRemovedAtIsNull(PROJECT_ID)).thenReturn(currentParticipants);

        // 하린은 팀을 나갔다. 참여자 행은 남아 있어도 현재 참여자가 아니다
        when(teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNotNull(TEAM_ID, HARIN)).thenReturn(true);
        when(projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNull(PROJECT_ID, HARIN)).thenReturn(true);
    }

    /** 상태 변경은 메모리의 업무 객체를 직접 고친다. 새 행을 저장(save)하지 않는다 */
    @AfterEach
    void neverSavesNewRow() {
        verify(taskRepository, never()).save(any());
    }

    // ───────── TASK-6 시작 ─────────

    @Nested
    @DisplayName("startTask (TASK-6 시작)")
    class StartTask {

        @Test
        @DisplayName("성공: 할 일·담당자 지민·version 0 → 진행 중, version 1, 다음 버튼은 검토 요청")
        void assigneeStartsTodoTask() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            TaskDetailResponse response = taskService.startTask(TASK_ID, versionRequest(0L), JIMIN);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(response.getVersion()).isEqualTo(1L);
            assertThat(response.getActions().getRequestReview()).isNotNull();
            assertThat(response.getActions().getStart()).isNull();
        }

        @Test
        @DisplayName("실패: 담당자가 아닌 민수가 시작 → 403 NO_PERMISSION, 할 일·version 0 유지")
        void nonAssigneeCannotStart() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.startTask(TASK_ID, versionRequest(0L), MINSU));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }

        @Test
        @DisplayName("실패: 이미 진행 중인 업무를 시작 → 403 INVALID_TRANSITION, 상태 유지")
        void cannotStartInProgressTask() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.startTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
        }

        @Test
        @DisplayName("실패: 받은 version 5, 저장된 version 0 → 409 STALE, 상태 유지")
        void staleVersion() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ApiException exception = catchThrowableOfType(ApiException.class,
                    () -> taskService.startTask(TASK_ID, versionRequest(5L), JIMIN));

            assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(exception.getCode()).isEqualTo("STALE");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }

        @Test
        @DisplayName("실패: 종료 승인 대기(CLOSING) 프로젝트 → 403 PROJECT_NOT_ACTIVE, 상태 유지 (P5)")
        void closingProject() {
            givenProject(ProjectStatus.CLOSING);
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.startTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("PROJECT_NOT_ACTIVE");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }

        @Test
        @DisplayName("실패: 제외된 참여자(지민의 참여자 행 없음) → 403 NO_PERMISSION, 상태 유지")
        void removedParticipant() {
            when(projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNull(PROJECT_ID, JIMIN)).thenReturn(false);
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.startTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }

        @Test
        @DisplayName("실패: 다른 팀 사람 → 404 (업무가 없는 것처럼), 상태 유지")
        void outsiderGetsNotFound() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchThrowableOfType(ResponseStatusException.class,
                    () -> taskService.startTask(TASK_ID, versionRequest(0L), OUTSIDER));

            assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }

        @Test
        @DisplayName("실패: 없는 업무 9999 → 404")
        void taskNotFound() {
            when(taskRepository.findById(9999L)).thenReturn(Optional.empty());

            ResponseStatusException exception = catchThrowableOfType(ResponseStatusException.class,
                    () -> taskService.startTask(9999L, versionRequest(0L), JIMIN));

            assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }
    }

    // ───────── TASK-7 검토 요청 ─────────

    @Nested
    @DisplayName("requestReview (TASK-7 검토 요청)")
    class RequestReview {

        @Test
        @DisplayName("성공: 진행 중·담당자 지민이 검토자 민수 지정 → 검토 중, 검토자 민수, version 1")
        void assigneeRequestsReview() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            TaskDetailResponse response = taskService.requestReview(TASK_ID, reviewRequest(MINSU, 0L), JIMIN);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_REVIEW);
            assertThat(task.getReviewerId()).isEqualTo(MINSU);
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getReviewer().getName()).isEqualTo("민수");
            assertThat(response.getFlags()).contains("REVIEW_WAITING");
            assertThat(response.getActions().getCancelReview()).isNotNull();
        }

        @Test
        @DisplayName("실패: 자기 자신(지민)을 검토자로 → 400 VALIDATION(fields.reviewerId), 상태 유지")
        void cannotChooseSelf() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ApiException exception = catchThrowableOfType(ApiException.class,
                    () -> taskService.requestReview(TASK_ID, reviewRequest(JIMIN, 0L), JIMIN));

            assertValidationOn(exception, "reviewerId");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
            assertThat(task.getReviewerId()).isNull();
        }

        @Test
        @DisplayName("실패: 팀을 나간 하린을 검토자로 → 400 VALIDATION, 상태 유지")
        void cannotChooseLeftMember() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ApiException exception = catchThrowableOfType(ApiException.class,
                    () -> taskService.requestReview(TASK_ID, reviewRequest(HARIN, 0L), JIMIN));

            assertValidationOn(exception, "reviewerId");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
        }

        @Test
        @DisplayName("실패: 담당자가 아닌 도윤이 요청 → 403 NO_PERMISSION, 상태 유지")
        void nonAssigneeCannotRequest() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.requestReview(TASK_ID, reviewRequest(MINSU, 0L), DOYUN));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
        }

        @Test
        @DisplayName("실패: 할 일 상태에서 검토 요청 → 403 INVALID_TRANSITION, 상태 유지")
        void cannotRequestFromTodo() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.requestReview(TASK_ID, reviewRequest(MINSU, 0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }
    }

    // ───────── TASK-8 검토 요청 취소 ─────────

    @Nested
    @DisplayName("cancelReview (TASK-8 검토 요청 취소)")
    class CancelReview {

        @Test
        @DisplayName("성공: 검토 중·담당자 지민이 취소 → 진행 중, 검토자 비움, version 1 (P6)")
        void assigneeCancels() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            TaskDetailResponse response = taskService.cancelReview(TASK_ID, versionRequest(0L), JIMIN);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getReviewerId()).isNull();
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getReviewer()).isNull();
        }

        @Test
        @DisplayName("실패: 검토자 민수가 취소 → 403 NO_PERMISSION, 검토 중·검토자 유지")
        void reviewerCannotCancel() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.cancelReview(TASK_ID, versionRequest(0L), MINSU));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.IN_REVIEW, 0L);
            assertThat(task.getReviewerId()).isEqualTo(MINSU);
        }

        @Test
        @DisplayName("실패: 진행 중 상태에서 취소 → 403 INVALID_TRANSITION, 상태 유지")
        void cannotCancelInProgress() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.cancelReview(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
        }
    }

    // ───────── TASK-9 완료 ─────────

    @Nested
    @DisplayName("completeTask (TASK-9 완료)")
    class CompleteTask {

        @Test
        @DisplayName("성공: 검토 중·검토자 민수가 완료 → 완료, 완료한 사람 민수, 완료 시각 기록, 검토자 비움")
        void reviewerCompletes() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            TaskDetailResponse response = taskService.completeTask(TASK_ID, versionRequest(0L), MINSU);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.DONE);
            assertThat(task.getCompletedBy()).isEqualTo(MINSU);
            assertThat(task.getCompletedAt()).isNotNull();
            assertThat(task.getReviewerId()).isNull();
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getCompletedBy().getName()).isEqualTo("민수");
            assertThat(response.getActions().getReopen()).isNotNull();
        }

        @Test
        @DisplayName("성공: 참여자가 담당자 지민뿐 + 진행 중 → 지민이 검토 없이 완료")
        void soleParticipantCompletesDirectly() {
            currentParticipants.removeIf(participant -> !participant.getUserId().equals(JIMIN));
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            TaskDetailResponse response = taskService.completeTask(TASK_ID, versionRequest(0L), JIMIN);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.DONE);
            assertThat(task.getCompletedBy()).isEqualTo(JIMIN);
            assertThat(response.getStatus()).isEqualTo(TaskStatus.DONE);
        }

        @Test
        @DisplayName("실패: 다른 참여자가 있는데 담당자가 진행 중 업무를 바로 완료 → 403 INVALID_TRANSITION, 상태 유지")
        void assigneeMustRequestReviewWhenOthersExist() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.completeTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
            assertThat(task.getCompletedBy()).isNull();
        }

        @Test
        @DisplayName("실패: 검토 중 업무를 담당자 지민이 완료 → 403 NO_PERMISSION, 상태 유지")
        void assigneeCannotCompleteInReview() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.completeTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.IN_REVIEW, 0L);
        }

        @Test
        @DisplayName("실패: 할 일 상태에서 완료 → 403 INVALID_TRANSITION, 상태 유지")
        void cannotCompleteTodo() {
            Task task = givenTask(TaskStatus.TODO, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(() -> taskService.completeTask(TASK_ID, versionRequest(0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.TODO, 0L);
        }
    }

    // ───────── TASK-10 수정 요청 ─────────

    @Nested
    @DisplayName("requestChanges (TASK-10 수정 요청)")
    class RequestChanges {

        @Test
        @DisplayName("성공: 검토자 민수가 이유 \" 표를 고쳐 주세요 \" → 진행 중, 검토자 비움, 이유는 앞뒤 공백 제거, flags에 CHANGES_REQUESTED")
        void reviewerRequestsChanges() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            TaskDetailResponse response = taskService.requestChanges(TASK_ID, reasonRequest(" 표를 고쳐 주세요 ", 0L), MINSU);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getReviewerId()).isNull();
            assertThat(task.getFeedbackType()).isEqualTo(FeedbackType.CHANGES);
            assertThat(task.getFeedbackReason()).isEqualTo("표를 고쳐 주세요");
            assertThat(task.getFeedbackBy()).isEqualTo(MINSU);
            assertThat(task.getFeedbackAt()).isNotNull();
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getFlags()).contains("CHANGES_REQUESTED");
            assertThat(response.getFeedback().getBy().getName()).isEqualTo("민수");
        }

        @Test
        @DisplayName("실패: 검토자가 아닌 서연이 수정 요청 → 403 NO_PERMISSION, 검토 중 유지, 이유 저장 안 됨")
        void nonReviewerCannotRequestChanges() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.requestChanges(TASK_ID, reasonRequest("이유", 0L), SEOYEON));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.IN_REVIEW, 0L);
            assertThat(task.getFeedbackType()).isNull();
        }

        @Test
        @DisplayName("실패: 다른 사람이 먼저 바꿔 version 3인데 0으로 요청 → 409 STALE, 상태 유지")
        void staleVersion() {
            Task task = givenTask(TaskStatus.IN_REVIEW, JIMIN, MINSU, null);
            ReflectionTestUtils.setField(task, "version", 3L);

            ApiException exception = catchThrowableOfType(ApiException.class,
                    () -> taskService.requestChanges(TASK_ID, reasonRequest("이유", 0L), MINSU));

            assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(exception.getCode()).isEqualTo("STALE");
            assertUnchanged(task, TaskStatus.IN_REVIEW, 3L);
            assertThat(task.getFeedbackType()).isNull();
        }
    }

    // ───────── TASK-11 완료 되돌리기 ─────────

    @Nested
    @DisplayName("reopenTask (TASK-11 완료 되돌리기)")
    class ReopenTask {

        @Test
        @DisplayName("성공: 완료한 민수가 되돌림, 담당자 지민은 참여자 → 진행 중, 완료 기록 비움, 이유 REOPEN (P10)")
        void completerReopens() {
            Task task = givenTask(TaskStatus.DONE, JIMIN, null, MINSU);

            TaskDetailResponse response = taskService.reopenTask(TASK_ID, reasonRequest("그림이 빠졌어요", 0L), MINSU);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getAssigneeId()).isEqualTo(JIMIN);
            assertThat(task.getCompletedBy()).isNull();
            assertThat(task.getCompletedAt()).isNull();
            assertThat(task.getFeedbackType()).isEqualTo(FeedbackType.REOPEN);
            assertThat(task.getFeedbackReason()).isEqualTo("그림이 빠졌어요");
            assertThat(task.getVersion()).isEqualTo(1L);
            assertThat(response.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        }

        @Test
        @DisplayName("성공: 담당자 하린이 팀을 나감 → 담당자·마감일·크기를 비운 할 일 (P24, P33)")
        void reopenWithoutLeftAssignee() {
            Task task = givenTask(TaskStatus.DONE, HARIN, null, MINSU);

            TaskDetailResponse response = taskService.reopenTask(TASK_ID, reasonRequest("다시 확인", 0L), MINSU);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
            assertThat(task.getAssigneeId()).isNull();
            assertThat(task.getDueDate()).isNull();
            assertThat(task.getSize()).isNull();
            assertThat(response.getAssignee()).isNull();
            assertThat(response.getFlags()).contains("UNASSIGNED");
        }

        @Test
        @DisplayName("성공: 완료한 하린이 팀을 나감 → 만든 사람 서연이 되돌림 (P10)")
        void creatorReopensWhenCompleterLeft() {
            Task task = givenTask(TaskStatus.DONE, JIMIN, null, HARIN);

            taskService.reopenTask(TASK_ID, reasonRequest("다시 확인", 0L), SEOYEON);

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getFeedbackBy()).isEqualTo(SEOYEON);
        }

        @Test
        @DisplayName("실패: 완료한 민수가 참여자인데 만든 사람 서연이 되돌림 → 403 NO_PERMISSION, 완료 유지")
        void creatorCannotReopenWhenCompleterIsParticipant() {
            Task task = givenTask(TaskStatus.DONE, JIMIN, null, MINSU);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.reopenTask(TASK_ID, reasonRequest("이유", 0L), SEOYEON));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.DONE, 0L);
            assertThat(task.getCompletedBy()).isEqualTo(MINSU);
        }

        @Test
        @DisplayName("실패: 담당자 지민이 되돌림(완료한 사람 아님) → 403 NO_PERMISSION, 완료 유지")
        void assigneeCannotReopen() {
            Task task = givenTask(TaskStatus.DONE, JIMIN, null, MINSU);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.reopenTask(TASK_ID, reasonRequest("이유", 0L), JIMIN));

            assertThat(exception.getReason()).isEqualTo("NO_PERMISSION");
            assertUnchanged(task, TaskStatus.DONE, 0L);
        }

        @Test
        @DisplayName("실패: 진행 중 업무를 만든 사람이 되돌림 → 403 INVALID_TRANSITION, 상태 유지")
        void cannotReopenInProgress() {
            Task task = givenTask(TaskStatus.IN_PROGRESS, JIMIN, null, null);

            ResponseStatusException exception = catchForbidden(
                    () -> taskService.reopenTask(TASK_ID, reasonRequest("이유", 0L), SEOYEON));

            assertThat(exception.getReason()).isEqualTo("INVALID_TRANSITION");
            assertUnchanged(task, TaskStatus.IN_PROGRESS, 0L);
            assertThat(task.getFeedbackType()).isNull();
        }
    }

    // ───────── 준비와 확인 도우미 ─────────

    private void givenProject(ProjectStatus status) {
        Project project = new Project(PROJECT_ID, TEAM_ID, SEOYEON, "중간 발표 준비", status, null);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));
    }

    private void givenUser(Long id, String name) {
        Instant createdAt = Instant.now().minusSeconds(30 * 24 * 3600);
        User user = new User(id, "user" + id + "@example.com", "hash", name, createdAt, null, createdAt);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
    }

    /** 프로젝트 100의 업무 1003. 마감일 5일 뒤, 크기 보통, 만든 사람 서연, version 0 */
    private Task givenTask(TaskStatus status, Long assigneeId, Long reviewerId, Long completedBy) {
        Instant createdAt = Instant.now().minusSeconds(24 * 3600);
        Instant completedAt = completedBy == null ? null : Instant.now().minusSeconds(3600);
        Task task = new Task(PROJECT_ID, "설문 결과 분석", null, SEOYEON,
                assigneeId, LocalDate.now().plusDays(5), TaskSize.MEDIUM, status,
                reviewerId, completedBy, completedAt,
                null, null, null, null, createdAt);
        task.assignId(TASK_ID);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        return task;
    }

    private TaskVersionRequest versionRequest(Long version) {
        TaskVersionRequest request = new TaskVersionRequest();
        ReflectionTestUtils.setField(request, "version", version);
        return request;
    }

    private TaskReviewRequest reviewRequest(Long reviewerId, Long version) {
        TaskReviewRequest request = new TaskReviewRequest();
        ReflectionTestUtils.setField(request, "reviewerId", reviewerId);
        ReflectionTestUtils.setField(request, "version", version);
        return request;
    }

    private TaskReasonRequest reasonRequest(String reason, Long version) {
        TaskReasonRequest request = new TaskReasonRequest();
        ReflectionTestUtils.setField(request, "reason", reason);
        ReflectionTestUtils.setField(request, "version", version);
        return request;
    }

    /** 403 오류를 받아 돌려준다. 사유(reason)는 각 테스트가 확인한다 */
    private ResponseStatusException catchForbidden(Runnable call) {
        ResponseStatusException exception = catchThrowableOfType(ResponseStatusException.class, call::run);
        assertThat(exception).as("403 오류가 나야 한다").isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        return exception;
    }

    private void assertValidationOn(ApiException exception, String field) {
        assertThat(exception).as("400 VALIDATION 오류가 나야 한다").isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getCode()).isEqualTo("VALIDATION");
        assertThat(exception.getFields()).extracting("field").containsExactly(field);
    }

    /** 실패한 요청은 업무의 상태와 version을 바꾸지 않는다 */
    private void assertUnchanged(Task task, TaskStatus expectedStatus, Long expectedVersion) {
        assertThat(task.getStatus()).isEqualTo(expectedStatus);
        assertThat(task.getVersion()).isEqualTo(expectedVersion);
    }
}
