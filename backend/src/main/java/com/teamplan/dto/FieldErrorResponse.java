package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 오류 응답의 항목별 문구 (api-spec 2.4 fields) */
@Getter
@AllArgsConstructor
public class FieldErrorResponse {

    private String field;
    private String message;
}
