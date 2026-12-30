package com.teamplan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.teamplan.dto.UserRef;
import com.teamplan.service.AuthService;
import com.teamplan.service.ProjectService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final AuthService authService;

    /** PROJ-12 참여자 목록 (W5 검토자 후보) */
    @GetMapping("/api/projects/{projectId}/participants")
    public ResponseEntity<List<UserRef>> getParticipants(@PathVariable Long projectId,
                                                         @AuthenticationPrincipal Jwt jwt) {
        Long currentUserId = authService.getVerifiedUserId(jwt);
        List<UserRef> response = projectService.getParticipants(projectId, currentUserId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
