package com.teamplan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** TASK-6 시작, TASK-8 검토 요청 취소, TASK-9 완료 요청 (api-spec 9장) */
@Getter
@NoArgsConstructor
public class TaskVersionRequest {

    @NotNull(message = "업무 버전이 필요해요")
    private Long version;
}
