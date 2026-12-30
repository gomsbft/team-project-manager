package com.teamplan.dto;

import java.util.List;

import com.teamplan.entity.TaskSize;
import com.teamplan.entity.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 업무 줄 (api-spec 2.5 TaskRow). TASK-1 등록 응답과 TASK-12 목록에서 쓴다 */
@Getter
@AllArgsConstructor
public class TaskRowResponse {

    private Long id;
    private String title;
    private Long projectId;
    private String projectName;
    private UserRef assignee;       // null이면 담당자 미정
    private DueResponse due;
    private TaskSize size;          // null 가능
    private TaskStatus status;
    private List<String> flags;     // OVERDUE, SOON, REVIEW_WAITING, UNASSIGNED, CHANGES_REQUESTED, PROJECT_CLOSING
    private String endLabel;        // INCOMPLETE, STOPPED, null
    private Long version;
}
