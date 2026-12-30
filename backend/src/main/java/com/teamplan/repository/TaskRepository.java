package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.Task;

/**
 * 업무 임시 저장소. DB를 연결하기 전까지 ArrayList에 둔다.
 * 등록과 목록 조회가 이 객체 하나를 함께 쓴다. 여러 요청이 동시에 와도 목록이 깨지지 않도록 메서드를 synchronized로 둔다.
 */
@Repository
public class TaskRepository {

    private static final long FIRST_ID = 1001L;

    private final List<Task> tasks = new ArrayList<>();
    private long nextId = FIRST_ID;

    /** ID가 없으면 다음 번호를 붙여 저장한다 */
    public synchronized Task save(Task task) {
        if (task.getId() == null) {
            task.assignId(nextId);
            nextId = nextId + 1;
        }
        tasks.add(task);
        return task;
    }

    public synchronized Optional<Task> findById(Long id) {
        for (Task task : tasks) {
            if (task.getId().equals(id)) {
                return Optional.of(task);
            }
        }
        return Optional.empty();
    }

    /** 프로젝트의 업무 전체. 돌려준 목록을 정렬해도 저장소는 바뀌지 않는다 */
    public synchronized List<Task> findByProjectId(Long projectId) {
        List<Task> result = new ArrayList<>();
        for (Task task : tasks) {
            if (task.getProjectId().equals(projectId)) {
                result.add(task);
            }
        }
        return result;
    }
}
