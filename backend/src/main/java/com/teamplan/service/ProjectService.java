package com.teamplan.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.teamplan.dto.UserRef;
import com.teamplan.entity.Project;
import com.teamplan.entity.ProjectParticipant;
import com.teamplan.entity.ProjectStatus;
import com.teamplan.entity.Team;
import com.teamplan.entity.User;
import com.teamplan.repository.ProjectParticipantRepository;
import com.teamplan.repository.ProjectRepository;
import com.teamplan.repository.TeamMemberRepository;
import com.teamplan.repository.TeamRepository;
import com.teamplan.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ProjectRepository projectRepository;
    private final ProjectParticipantRepository projectParticipantRepository;

    /**
     * PROJ-12 참여자 목록 (api-spec 7장). 현재 참여자만, 추가된 순서대로.
     * 볼 수 있는 범위는 TASK-12와 같다: 현재 팀원만, 승인 대기·거절된 프로젝트는 만든 사람과 팀장만.
     */
    public List<UserRef> getParticipants(Long projectId, Long currentUserId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), currentUserId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (project.getStatus() == ProjectStatus.PENDING || project.getStatus() == ProjectStatus.REJECTED) {
            Team team = teamRepository.findById(project.getTeamId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            boolean isCreator = project.getCreatorId().equals(currentUserId);
            boolean isLeader = team.getLeaderId().equals(currentUserId);
            if (!isCreator && !isLeader) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }

        List<UserRef> result = new ArrayList<>();
        for (ProjectParticipant participant : projectParticipantRepository.findByProjectIdAndRemovedAtIsNull(projectId)) {
            Long userId = participant.getUserId();
            // 팀을 나간 사람은 참여자가 아니다 (api-spec 2.2)
            if (!teamMemberRepository.existsByTeamIdAndUserIdAndLeftAtIsNull(project.getTeamId(), userId)) {
                continue;
            }
            User user = userRepository.findById(userId).orElseThrow();
            result.add(new UserRef(user.getId(), user.getName(), "ACTIVE"));
        }
        return result;
    }
}
