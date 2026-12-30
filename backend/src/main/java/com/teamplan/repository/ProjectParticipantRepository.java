package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.ProjectParticipant;

/** 프로젝트 참여자 임시 저장소. DB를 연결하기 전까지 ArrayList에 둔다 */
@Repository
public class ProjectParticipantRepository {

    private final List<ProjectParticipant> participants = new ArrayList<>();

    public ProjectParticipant save(ProjectParticipant participant) {
        participants.add(participant);
        return participant;
    }

    /** 현재 참여자인지 (removed_at이 비어 있는 행이 있는지) */
    public boolean existsByProjectIdAndUserIdAndRemovedAtIsNull(Long projectId, Long userId) {
        for (ProjectParticipant participant : participants) {
            if (participant.getProjectId().equals(projectId) && participant.getUserId().equals(userId)
                    && participant.getRemovedAt() == null) {
                return true;
            }
        }
        return false;
    }

    /** 프로젝트의 현재 참여자 행. 추가된 순서대로 */
    public List<ProjectParticipant> findByProjectIdAndRemovedAtIsNull(Long projectId) {
        List<ProjectParticipant> result = new ArrayList<>();
        for (ProjectParticipant participant : participants) {
            if (participant.getProjectId().equals(projectId) && participant.getRemovedAt() == null) {
                result.add(participant);
            }
        }
        return result;
    }

    /** 제외된 참여자인지 (removed_at이 채워진 행이 있는지) */
    public boolean existsByProjectIdAndUserIdAndRemovedAtIsNotNull(Long projectId, Long userId) {
        for (ProjectParticipant participant : participants) {
            if (participant.getProjectId().equals(projectId) && participant.getUserId().equals(userId)
                    && participant.getRemovedAt() != null) {
                return true;
            }
        }
        return false;
    }
}
