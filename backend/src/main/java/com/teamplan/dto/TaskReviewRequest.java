package com.teamplan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** TASK-7 검토 요청 (api-spec 9장) */
@Getter
@NoArgsConstructor
public class TaskReviewRequest {

    @NotNull(message = "검토자를 골라 주세요")
    private Long reviewerId;

    @NotNull(message = "업무 버전이 필요해요")
    private Long version;
}
