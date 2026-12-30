package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.Project;

/** 프로젝트 임시 저장소. DB를 연결하기 전까지 ArrayList에 둔다 */
@Repository
public class ProjectRepository {

    private final List<Project> projects = new ArrayList<>();

    public Project save(Project project) {
        projects.add(project);
        return project;
    }

    public Optional<Project> findById(Long id) {
        for (Project project : projects) {
            if (project.getId().equals(id)) {
                return Optional.of(project);
            }
        }
        return Optional.empty();
    }
}
