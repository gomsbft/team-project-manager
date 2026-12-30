package com.teamplan.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.teamplan.dto.TaskCreateRequest;
import com.teamplan.dto.TaskRowResponse;
import com.teamplan.service.TaskService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@CrossOrigin(origins = "${cors.allowed-origin}")
public class TaskController {

    private final TaskService taskService;

    /** 인증을 연결하기 전까지 로그인한 사용자로 쓰는 개발용 사용자 (application.yaml의 dev.user-id) */
    @Value("${dev.user-id}")
    private Long devUserId;

    /** TASK-1 업무 등록 */
    @PostMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<TaskRowResponse> createTask(@PathVariable Long projectId,
                                                      @Valid @RequestBody TaskCreateRequest request) {
        TaskRowResponse response = taskService.createTask(projectId, request, devUserId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /** TASK-12 업무 목록 */
    @GetMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<List<TaskRowResponse>> getProjectTasks(@PathVariable Long projectId) {
        List<TaskRowResponse> response = taskService.getProjectTasks(projectId, devUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
