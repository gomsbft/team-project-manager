package com.teamplan.dto;

import java.util.List;

import com.teamplan.entity.ProjectStatus;
import com.teamplan.entity.TaskSize;
import com.teamplan.entity.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** TaskDetail: TASK-2부터 TASK-11까지가 돌려주는 본문 (api-spec 9장). 앞 11개는 TaskRow와 같다 */
@Getter
@AllArgsConstructor
public class TaskDetailResponse {

    private Long id;
    private String title;
    private Long projectId;
    private String projectName;
    private UserRef assignee;
    private DueResponse due;
    private TaskSize size;
    private TaskStatus status;
    private List<String> flags;
    private String endLabel;
    private Long version;

    private String description;
    private UserRef createdBy;
    private UserRef reviewer;
    private UserRef completedBy;
    private String completedAt;   // ISO 8601, 한국 시간 오프셋
    private FeedbackResponse feedback;
    private ProjectStatus projectStatus;
    private TaskActionsResponse actions;
}
