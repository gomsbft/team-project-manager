package com.teamplan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** TASK-10 수정 요청, TASK-11 완료 되돌리기 (api-spec 9장, ui-spec W6) */
@Getter
@NoArgsConstructor
public class TaskReasonRequest {

    @NotBlank(message = "이유를 입력해 주세요")
    @Size(max = 500, message = "500자까지 입력할 수 있어요")
    private String reason;

    @NotNull(message = "업무 버전이 필요해요")
    private Long version;
}
