package com.teamplan.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;

import com.teamplan.dto.FieldErrorResponse;

import lombok.Getter;

/**
 * api-spec 2.4 오류 응답의 fields·details까지 담아야 하는 오류.
 * 간단한 오류는 ResponseStatusException을 쓴다. ApiExceptionHandler가 둘 다 오류 형식으로 바꾼다.
 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<FieldErrorResponse> fields;
    private final Map<String, Object> details;

    public ApiException(HttpStatus status, String code, String message,
                        List<FieldErrorResponse> fields, Map<String, Object> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = fields;
        this.details = details;
    }
}
