package com.teamplan.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.teamplan.dto.ActionResponse;
import com.teamplan.dto.DueResponse;
import com.teamplan.dto.FeedbackResponse;
import com.teamplan.dto.FieldErrorResponse;
import com.teamplan.dto.TaskActionsResponse;
import com.teamplan.dto.TaskCreateRequest;
import com.teamplan.dto.TaskDetailResponse;
import com.teamplan.dto.TaskReasonRequest;
import com.teamplan.dto.TaskReviewRequest;
import com.teamplan.dto.TaskVersionRequest;
import com.teamplan.dto.TaskRowResponse;
import com.teamplan.dto.UserRef;
import com.teamplan.entity.CloseType;
import com.teamplan.entity.FeedbackType;
import com.teamplan.entity.Project;
import com.teamplan.entity.ProjectParticipant;
import com.teamplan.entity.ProjectStatus;
import com.teamplan.entity.Task;
import com.teamplan.entity.TaskStatus;
import com.teamplan.entity.Team;
import com.teamplan.entity.User;
import com.teamplan.repository.ProjectParticipantRepository;
import com.teamplan.repository.ProjectRepository;
import com.teamplan.repository.TaskRepository;
import com.teamplan.repository.TeamMemberRepository;
import com.teamplan.repository.TeamRepository;
import com.teamplan.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final int SOON_DAYS = 3;

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ProjectRepository projectRepository;
    private final ProjectParticipantRepository projectParticipantRepository;
    private final TaskRepository taskRepository;

    /**
     * TASK-1 업무 등록 (api-spec 9장). 직접 구현할 메서드.
     *
     * TODO 1. projectRepository.findById(projectId)로 프로젝트를 찾는다. 없으면 404
     * TODO 2. teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), currentUserId)로
     *         현재 팀원인지 확인한다. 아니면 404
     * TODO 3. projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNull(projectId, currentUserId)로
     *         현재 참여자인지 확인한다. 아니면 403 NO_PERMISSION
     * TODO 4. 프로젝트 상태가 ACTIVE가 아니면 403 PROJECT_NOT_ACTIVE
     * TODO 5. 제목의 앞뒤 공백을 지우고 new Task(projectId, title, currentUserId, Instant.now())로 만든다
     *         (status=TODO, 담당자·마감일·크기는 null, version=0)
     * TODO 6. taskRepository.save(task)로 저장하고 toTaskRow(저장한 업무)를 돌려준다. Controller가 201로 응답한다
     *
     * 오류는 ResponseStatusException으로 던지면 ApiExceptionHandler가 api-spec 2.4 형식으로 바꾼다.
     *   new ResponseStatusException(HttpStatus.NOT_FOUND)                       → 404 NOT_FOUND
     *   new ResponseStatusException(HttpStatus.FORBIDDEN, "NO_PERMISSION")      → 403 FORBIDDEN_ACTION
     *   new ResponseStatusException(HttpStatus.FORBIDDEN, "PROJECT_NOT_ACTIVE") → 403 FORBIDDEN_ACTION
     * 제목의 필수·길이 검사는 TaskCreateRequest와 @Valid가 먼저 한다.
     */
    public TaskRowResponse createTask(Long projectId, TaskCreateRequest request, Long currentUserId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /** TASK-12 업무 목록 (api-spec 9장). PROJ-2의 tasks와 같은 목록과 순서 */
    public List<TaskRowResponse> getProjectTasks(Long projectId, Long currentUserId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        // 현재 팀원이 아니면 프로젝트가 없는 것처럼 404 (architecture 3.3 팀 소속 확인)
        if (!teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), currentUserId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        List<TaskRowResponse> rows = new ArrayList<>();

        // 승인 대기·거절된 프로젝트는 만든 사람과 팀장만 볼 수 있고, 업무가 없으므로 빈 배열
        if (project.getStatus() == ProjectStatus.PENDING || project.getStatus() == ProjectStatus.REJECTED) {
            Team team = teamRepository.findById(project.getTeamId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            boolean isCreator = project.getCreatorId().equals(currentUserId);
            boolean isLeader = team.getLeaderId().equals(currentUserId);
            if (!isCreator && !isLeader) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return rows;
        }

        List<Task> tasks = taskRepository.findByProjectId(projectId);
        tasks.sort(this::compareForProjectView);
        for (Task task : tasks) {
            rows.add(toTaskRow(task));
        }
        return rows;
    }

    // ───────── 업무 상세와 상태 변경 (TASK-2, TASK-6~11) ─────────
    // 메모리 저장소의 업무 객체를 직접 고치므로, 확인과 변경 사이에 다른 요청이 끼지 않도록 synchronized로 둔다.
    // DB를 연결하면 @Transactional과 version(@Version)이 이 역할을 맡는다.

    /** TASK-2 업무 상세. 현재 팀원이 아니면 404 */
    public TaskDetailResponse getTaskDetail(Long taskId, Long currentUserId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Project project = findViewableProject(task, currentUserId);
        return toTaskDetail(task, project, currentUserId);
    }

    /** TASK-6 시작. 담당자만, 할 일에서만 */
    public synchronized TaskDetailResponse startTask(Long taskId, TaskVersionRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (!currentUserId.equals(task.getAssigneeId())) {
            throw forbidden("NO_PERMISSION");
        }
        if (task.getStatus() != TaskStatus.TODO) {
            throw forbidden("INVALID_TRANSITION");
        }
        task.start(Instant.now());
        return toTaskDetail(task, project, currentUserId);
    }

    /** TASK-7 검토 요청. 담당자만, 진행 중에서만. 검토자는 담당자를 뺀 현재 참여자 */
    public synchronized TaskDetailResponse requestReview(Long taskId, TaskReviewRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (!currentUserId.equals(task.getAssigneeId())) {
            throw forbidden("NO_PERMISSION");
        }
        if (task.getStatus() != TaskStatus.IN_PROGRESS) {
            throw forbidden("INVALID_TRANSITION");
        }
        Long reviewerId = request.getReviewerId();
        if (reviewerId.equals(task.getAssigneeId()) || !isCurrentParticipant(project, reviewerId)) {
            List<FieldErrorResponse> fields = new ArrayList<>();
            fields.add(new FieldErrorResponse("reviewerId", "담당자를 뺀 참여자 중에서 골라 주세요"));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION", "입력한 내용을 확인해 주세요", fields, null);
        }
        task.requestReview(reviewerId, Instant.now());
        return toTaskDetail(task, project, currentUserId);
    }

    /** TASK-8 검토 요청 취소. 담당자만, 검토 중에서만 */
    public synchronized TaskDetailResponse cancelReview(Long taskId, TaskVersionRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (!currentUserId.equals(task.getAssigneeId())) {
            throw forbidden("NO_PERMISSION");
        }
        if (task.getStatus() != TaskStatus.IN_REVIEW) {
            throw forbidden("INVALID_TRANSITION");
        }
        task.cancelReview(Instant.now());
        return toTaskDetail(task, project, currentUserId);
    }

    /**
     * TASK-9 완료. 둘 중 하나
     * - 검토 중이고 내가 검토자
     * - 진행 중이고 내가 담당자이며, 담당자 외에 다른 현재 참여자가 없음
     */
    public synchronized TaskDetailResponse completeTask(Long taskId, TaskVersionRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (task.getStatus() == TaskStatus.IN_REVIEW) {
            if (!currentUserId.equals(task.getReviewerId())) {
                throw forbidden("NO_PERMISSION");
            }
        } else if (task.getStatus() == TaskStatus.IN_PROGRESS) {
            if (!currentUserId.equals(task.getAssigneeId())) {
                throw forbidden("NO_PERMISSION");
            }
            // 다른 참여자가 있으면 검토를 거쳐야 한다
            if (hasOtherParticipants(project, task.getAssigneeId())) {
                throw forbidden("INVALID_TRANSITION");
            }
        } else {
            throw forbidden("INVALID_TRANSITION");
        }
        task.complete(currentUserId, Instant.now());
        return toTaskDetail(task, project, currentUserId);
    }

    /** TASK-10 수정 요청. 검토자만, 검토 중에서만 */
    public synchronized TaskDetailResponse requestChanges(Long taskId, TaskReasonRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (!currentUserId.equals(task.getReviewerId())) {
            throw forbidden("NO_PERMISSION");
        }
        if (task.getStatus() != TaskStatus.IN_REVIEW) {
            throw forbidden("INVALID_TRANSITION");
        }
        task.requestChanges(request.getReason().trim(), currentUserId, Instant.now());
        return toTaskDetail(task, project, currentUserId);
    }

    /**
     * TASK-11 완료 되돌리기. 완료에서만.
     * 완료 처리한 사람이 할 수 있고, 그 사람이 현재 참여자가 아니면 만든 사람이 한다 (P10).
     * 담당자가 현재 참여자가 아니면 담당자·마감일·크기를 비운 할 일이 된다 (P24, P33).
     */
    public synchronized TaskDetailResponse reopenTask(Long taskId, TaskReasonRequest request, Long currentUserId) {
        Task task = findTaskForChange(taskId, request.getVersion(), currentUserId);
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        if (!currentUserId.equals(findReopener(task, project))) {
            throw forbidden("NO_PERMISSION");
        }
        if (task.getStatus() != TaskStatus.DONE) {
            throw forbidden("INVALID_TRANSITION");
        }
        String reason = request.getReason().trim();
        if (task.getAssigneeId() != null && isCurrentParticipant(project, task.getAssigneeId())) {
            task.reopen(reason, currentUserId, Instant.now());
        } else {
            task.reopenWithoutAssignee(reason, currentUserId, Instant.now());
        }
        return toTaskDetail(task, project, currentUserId);
    }

    /**
     * 상태 변경 전 공통 확인 (api-spec 9장 "업무 API의 공통 규칙", 2.3)
     * 1. 업무가 없거나 현재 팀원이 아니면 404
     * 2. 프로젝트가 진행 중이 아니면 403 PROJECT_NOT_ACTIVE
     * 3. 현재 참여자가 아니면 403 NO_PERMISSION
     * 4. 받은 version이 지금과 다르면 409 STALE
     */
    private Task findTaskForChange(Long taskId, Long version, Long currentUserId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Project project = findViewableProject(task, currentUserId);
        if (project.getStatus() != ProjectStatus.ACTIVE) {
            throw forbidden("PROJECT_NOT_ACTIVE");
        }
        if (!isCurrentParticipant(project, currentUserId)) {
            throw forbidden("NO_PERMISSION");
        }
        if (!task.getVersion().equals(version)) {
            throw new ApiException(HttpStatus.CONFLICT, "STALE", "업무가 바뀌었어요. 새로 불러올게요", null, null);
        }
        return task;
    }

    /** 업무의 프로젝트. 현재 팀원이 아니면 없는 것처럼 404 */
    private Project findViewableProject(Task task, Long currentUserId) {
        Project project = projectRepository.findById(task.getProjectId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), currentUserId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return project;
    }

    /** api-spec 2.2 참여자: 현재 팀원이면서 제외되지 않은 사람 */
    private boolean isCurrentParticipant(Project project, Long userId) {
        return teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), userId)
                && projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNull(project.getId(), userId);
    }

    /** 담당자 외에 검토자로 고를 수 있는 현재 참여자가 있는지 */
    private boolean hasOtherParticipants(Project project, Long assigneeId) {
        for (ProjectParticipant participant : projectParticipantRepository.findByProjectIdAndRemovedAtIsNull(project.getId())) {
            Long userId = participant.getUserId();
            if (!userId.equals(assigneeId) && isCurrentParticipant(project, userId)) {
                return true;
            }
        }
        return false;
    }

    /** 완료를 되돌릴 수 있는 사람: 완료 처리한 사람, 그 사람이 현재 참여자가 아니면 만든 사람 (P10) */
    private Long findReopener(Task task, Project project) {
        Long completedBy = task.getCompletedBy();
        if (completedBy != null && isCurrentParticipant(project, completedBy)) {
            return completedBy;
        }
        return project.getCreatorId();
    }

    private ResponseStatusException forbidden(String reason) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, reason);
    }

    /** 업무 상세(TaskDetail). 앞부분은 TaskRow와 같은 값을 쓴다 */
    private TaskDetailResponse toTaskDetail(Task task, Project project, Long currentUserId) {
        TaskRowResponse row = toTaskRow(task);

        FeedbackResponse feedback = null;
        if (task.getFeedbackType() != null) {
            feedback = new FeedbackResponse(task.getFeedbackType(), task.getFeedbackReason(),
                    toUserRef(task.getFeedbackBy(), project), toKoreanTime(task.getFeedbackAt()));
        }

        return new TaskDetailResponse(
                row.getId(), row.getTitle(), row.getProjectId(), row.getProjectName(), row.getAssignee(),
                row.getDue(), row.getSize(), row.getStatus(), row.getFlags(), row.getEndLabel(), row.getVersion(),
                task.getDescription(),
                toUserRef(task.getCreatedBy(), project),
                toUserRef(task.getReviewerId(), project),
                toUserRef(task.getCompletedBy(), project),
                toKoreanTime(task.getCompletedAt()),
                feedback,
                project.getStatus(),
                makeActions(task, project, currentUserId));
    }

    /**
     * 지금 사용자가 누를 수 있는 진행 버튼 (ui-spec ⑪ 버튼 표). 상태 변경 메서드와 같은 조건이다.
     * 진행 중이 아닌 프로젝트이거나 참여자가 아니면 모두 숨긴다(잠금).
     * 담당자 지정(W4), 수정, 삭제는 아직 구현하지 않아 null로 둔다.
     */
    private TaskActionsResponse makeActions(Task task, Project project, Long currentUserId) {
        ActionResponse start = null;
        ActionResponse requestReview = null;
        ActionResponse cancelReview = null;
        ActionResponse complete = null;
        ActionResponse requestChanges = null;
        ActionResponse reopen = null;

        if (project.getStatus() == ProjectStatus.ACTIVE && isCurrentParticipant(project, currentUserId)) {
            boolean isAssignee = currentUserId.equals(task.getAssigneeId());
            boolean isReviewer = currentUserId.equals(task.getReviewerId());
            ActionResponse allowed = new ActionResponse(true, null);

            if (task.getStatus() == TaskStatus.TODO && isAssignee) {
                start = allowed;
            }
            if (task.getStatus() == TaskStatus.IN_PROGRESS && isAssignee) {
                // 다른 참여자가 없으면 검토 요청 대신 직접 완료
                if (hasOtherParticipants(project, task.getAssigneeId())) {
                    requestReview = allowed;
                } else {
                    complete = allowed;
                }
            }
            if (task.getStatus() == TaskStatus.IN_REVIEW && isAssignee) {
                cancelReview = allowed;
            }
            if (task.getStatus() == TaskStatus.IN_REVIEW && isReviewer) {
                complete = allowed;
                requestChanges = allowed;
            }
            if (task.getStatus() == TaskStatus.DONE && currentUserId.equals(findReopener(task, project))) {
                reopen = allowed;
            }
        }

        return new TaskActionsResponse(start, requestReview, cancelReview, complete, requestChanges, reopen,
                null, null, null);
    }

    /** 시각을 한국 시간 오프셋(+09:00)의 ISO 8601 문자열로 (architecture 7.1) */
    private String toKoreanTime(Instant instant) {
        if (instant == null) {
            return null;
        }
        return OffsetDateTime.ofInstant(instant, KOREA_ZONE).toString();
    }

    /** 업무를 응답의 업무 줄(TaskRow)로 바꾼다. 등록 응답에서도 쓴다 */
    private TaskRowResponse toTaskRow(Task task) {
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow();
        DueResponse due = toDue(task, project);
        return new TaskRowResponse(
                task.getId(),
                task.getTitle(),
                project.getId(),
                project.getName(),
                toUserRef(task.getAssigneeId(), project),
                due,
                task.getSize(),
                task.getStatus(),
                makeFlags(task, project, due),
                makeEndLabel(task, project),
                task.getVersion());
    }

    /** api-spec 2.5 UserRef. 여럿에 해당하면 WITHDRAWN → LEFT_TEAM → REMOVED_PARTICIPANT 순으로 하나만 */
    private UserRef toUserRef(Long userId, Project project) {
        if (userId == null) {
            return null;
        }
        User user = userRepository.findById(userId).orElseThrow();
        String state = "ACTIVE";
        if (user.getWithdrawnAt() != null) {
            state = "WITHDRAWN";
        } else if (teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNotNull(project.getTeamId(), userId)) {
            state = "LEFT_TEAM";
        } else if (projectParticipantRepository.existsByProjectIdAndUserIdAndRemovedAtIsNotNull(project.getId(), userId)) {
            state = "REMOVED_PARTICIPANT";
        }
        return new UserRef(user.getId(), user.getName(), state);
    }

    /** erd 5장: DONE이 아니고 프로젝트가 CLOSED가 아닌 업무만 남은 날짜를 계산한다 */
    private DueResponse toDue(Task task, Project project) {
        LocalDate dueDate = task.getDueDate();
        if (dueDate == null) {
            return new DueResponse(null, null, "NONE");
        }
        // 완료·종료 업무의 daysLeft는 문서에 정해지지 않아 null로 둔다
        if (task.getStatus() == TaskStatus.DONE || project.getStatus() == ProjectStatus.CLOSED) {
            return new DueResponse(dueDate, null, "NONE");
        }
        LocalDate today = LocalDate.now(KOREA_ZONE);
        int daysLeft = (int) ChronoUnit.DAYS.between(today, dueDate);
        String status;
        if (daysLeft < 0) {
            status = "OVERDUE";
        } else if (daysLeft <= SOON_DAYS) {
            status = "SOON";      // 3일 전~당일
        } else {
            status = "NORMAL";    // 4일 이상
        }
        return new DueResponse(dueDate, daysLeft, status);
    }

    /** 지연 → 임박 → 검토 대기 → 미정 순서로 넣는다. 그 뒤 두 값의 순서는 문서에 정해지지 않았다 */
    private List<String> makeFlags(Task task, Project project, DueResponse due) {
        List<String> flags = new ArrayList<>();
        // 종료한 프로젝트는 flags 대신 endLabel로 표시한다 (문서 미정, 임시)
        if (project.getStatus() == ProjectStatus.CLOSED) {
            return flags;
        }
        if (due.getStatus().equals("OVERDUE")) {
            flags.add("OVERDUE");
        }
        if (due.getStatus().equals("SOON")) {
            flags.add("SOON");
        }
        if (task.getStatus() == TaskStatus.IN_REVIEW) {
            flags.add("REVIEW_WAITING");
        }
        if (task.getAssigneeId() == null) {
            flags.add("UNASSIGNED");
        }
        if (task.getStatus() == TaskStatus.IN_PROGRESS && task.getFeedbackType() == FeedbackType.CHANGES) {
            flags.add("CHANGES_REQUESTED");
        }
        if (project.getStatus() == ProjectStatus.CLOSING) {
            flags.add("PROJECT_CLOSING");
        }
        return flags;
    }

    /** erd 5장: CLOSED 프로젝트의 DONE이 아닌 업무. INCOMPLETE → 미완료, DISCARD → 중단 */
    private String makeEndLabel(Task task, Project project) {
        if (project.getStatus() != ProjectStatus.CLOSED || task.getStatus() == TaskStatus.DONE) {
            return null;
        }
        if (project.getCloseType() == CloseType.INCOMPLETE) {
            return "INCOMPLETE";
        }
        if (project.getCloseType() == CloseType.DISCARD) {
            return "STOPPED";
        }
        return null;   // COMPLETE는 끝나지 않은 업무가 있으면 할 수 없다 (P15)
    }

    /**
     * 상태 묶음(TODO → IN_PROGRESS → IN_REVIEW → DONE) 안에서 마감일이 가까운 순.
     * 마감일이 없으면 뒤로 가고, 같으면 등록순. 담당자 미정 업무는 마감일도 없으므로(P33) TODO 맨 아래에 등록순으로 놓인다.
     */
    private int compareForProjectView(Task a, Task b) {
        int byStatus = a.getStatus().compareTo(b.getStatus());
        if (byStatus != 0) {
            return byStatus;
        }
        if (a.getDueDate() != null && b.getDueDate() != null) {
            int byDueDate = a.getDueDate().compareTo(b.getDueDate());
            if (byDueDate != 0) {
                return byDueDate;
            }
        } else if (a.getDueDate() != null) {
            return -1;
        } else if (b.getDueDate() != null) {
            return 1;
        }
        return a.getId().compareTo(b.getId());
    }
}
