package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.TeamMember;

/** 팀 소속 임시 저장소. DB를 연결하기 전까지 ArrayList에 둔다 */
@Repository
public class TeamMemberRepository {

    private final List<TeamMember> teamMembers = new ArrayList<>();

    public TeamMember save(TeamMember teamMember) {
        teamMembers.add(teamMember);
        return teamMember;
    }

    /** 현재 팀원인지 (left_at이 비어 있는 행이 있는지) */
    public boolean existsByTeamIdAndUserIdAndLeftAtIsNull(Long teamId, Long userId) {
        for (TeamMember member : teamMembers) {
            if (member.getTeamId().equals(teamId) && member.getUserId().equals(userId) && member.getLeftAt() == null) {
                return true;
            }
        }
        return false;
    }

    /** 팀을 떠난 사람인지 (left_at이 채워진 행이 있는지) */
    public boolean existsByTeamIdAndUserIdAndLeftAtIsNotNull(Long teamId, Long userId) {
        for (TeamMember member : teamMembers) {
            if (member.getTeamId().equals(teamId) && member.getUserId().equals(userId) && member.getLeftAt() != null) {
                return true;
            }
        }
        return false;
    }
}
