package com.teamplan.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.teamplan.dto.DueResponse;
import com.teamplan.dto.TaskCreateRequest;
import com.teamplan.dto.TaskRowResponse;
import com.teamplan.dto.UserRef;
import com.teamplan.entity.CloseType;
import com.teamplan.entity.FeedbackType;
import com.teamplan.entity.Project;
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
