package com.teamplan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** TASK-1 업무 등록 요청 (api-spec 9장) */
@Getter
@NoArgsConstructor
public class TaskCreateRequest {

    @NotBlank(message = "제목을 입력해 주세요")
    @Size(max = 100, message = "100자까지 입력할 수 있어요")
    private String title;
}
