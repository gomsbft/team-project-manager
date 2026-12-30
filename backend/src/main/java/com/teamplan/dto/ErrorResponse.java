package com.teamplan.dto;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 오류 응답 (api-spec 2.4) */
@Getter
@AllArgsConstructor
public class ErrorResponse {

    private String code;
    private String message;
    private List<FieldErrorResponse> fields;   // VALIDATION일 때만
    private Map<String, Object> details;       // 예: reason
}
