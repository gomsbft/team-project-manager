package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.Team;

/** 팀 임시 저장소. DB를 연결하기 전까지 ArrayList에 둔다 */
@Repository
public class TeamRepository {

    private final List<Team> teams = new ArrayList<>();

    public Team save(Team team) {
        teams.add(team);
        return team;
    }

    public Optional<Team> findById(Long id) {
        for (Team team : teams) {
            if (team.getId().equals(id)) {
                return Optional.of(team);
            }
        }
        return Optional.empty();
    }
}
