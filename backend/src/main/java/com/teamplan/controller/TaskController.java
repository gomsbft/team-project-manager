package com.teamplan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.teamplan.dto.TaskCreateRequest;
import com.teamplan.dto.TaskDetailResponse;
import com.teamplan.dto.TaskReasonRequest;
import com.teamplan.dto.TaskReviewRequest;
import com.teamplan.dto.TaskRowResponse;
import com.teamplan.dto.TaskVersionRequest;
import com.teamplan.service.AuthService;
import com.teamplan.service.TaskService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final AuthService authService;

    /** TASK-1 업무 등록 */
    @PostMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<TaskRowResponse> createTask(@PathVariable Long projectId,
                                                      @Valid @RequestBody TaskCreateRequest request,
                                                      @AuthenticationPrincipal Jwt jwt) {
        // 검증된 JWT의 sub로 찾은 실제 회원. 요청 본문의 사용자 정보는 쓰지 않는다
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskRowResponse response = taskService.createTask(projectId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /** TASK-12 업무 목록 */
    @GetMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<List<TaskRowResponse>> getProjectTasks(@PathVariable Long projectId,
                                                                 @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        List<TaskRowResponse> response = taskService.getProjectTasks(projectId, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-2 업무 상세 */
    @GetMapping("/api/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTaskDetail(@PathVariable Long taskId,
                                                            @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.getTaskDetail(taskId, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-6 시작 */
    @PostMapping("/api/tasks/{taskId}/start")
    public ResponseEntity<TaskDetailResponse> startTask(@PathVariable Long taskId,
                                                        @Valid @RequestBody TaskVersionRequest request,
                                                        @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.startTask(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-7 검토 요청 */
    @PostMapping("/api/tasks/{taskId}/review-request")
    public ResponseEntity<TaskDetailResponse> requestReview(@PathVariable Long taskId,
                                                            @Valid @RequestBody TaskReviewRequest request,
                                                            @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.requestReview(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-8 검토 요청 취소 */
    @PostMapping("/api/tasks/{taskId}/review-cancel")
    public ResponseEntity<TaskDetailResponse> cancelReview(@PathVariable Long taskId,
                                                           @Valid @RequestBody TaskVersionRequest request,
                                                           @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.cancelReview(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-9 완료 */
    @PostMapping("/api/tasks/{taskId}/complete")
    public ResponseEntity<TaskDetailResponse> completeTask(@PathVariable Long taskId,
                                                           @Valid @RequestBody TaskVersionRequest request,
                                                           @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.completeTask(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-10 수정 요청 */
    @PostMapping("/api/tasks/{taskId}/request-changes")
    public ResponseEntity<TaskDetailResponse> requestChanges(@PathVariable Long taskId,
                                                             @Valid @RequestBody TaskReasonRequest request,
                                                             @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.requestChanges(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** TASK-11 완료 되돌리기 */
    @PostMapping("/api/tasks/{taskId}/reopen")
    public ResponseEntity<TaskDetailResponse> reopenTask(@PathVariable Long taskId,
                                                         @Valid @RequestBody TaskReasonRequest request,
                                                         @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        TaskDetailResponse response = taskService.reopenTask(taskId, request, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
