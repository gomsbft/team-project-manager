package com.teamplan.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.teamplan.dto.ErrorResponse;
import com.teamplan.dto.FieldErrorResponse;
import com.teamplan.service.ApiException;

/** 실패한 요청을 api-spec 2.4 오류 형식으로 바꾼다 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String VALIDATION_MESSAGE = "입력한 내용을 확인해 주세요";
    private static final String NOT_FOUND_MESSAGE = "찾을 수 없어요";

    /** @Valid 검사 실패 → 400 VALIDATION, 항목별 문구는 fields에 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<FieldErrorResponse> fields = new ArrayList<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fields.add(new FieldErrorResponse(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        ErrorResponse body = new ErrorResponse("VALIDATION", VALIDATION_MESSAGE, fields, null);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    /** JSON 형식 오류, 숫자가 아닌 ID → 400 VALIDATION */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception exception) {
        ErrorResponse body = new ErrorResponse("VALIDATION", VALIDATION_MESSAGE, null, null);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    /** fields·details가 필요한 오류 (예: DUPLICATE_EMAIL, INVALID_CREDENTIALS, EMAIL_NOT_VERIFIED) */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException exception) {
        ErrorResponse body = new ErrorResponse(exception.getCode(), exception.getMessage(),
                exception.getFields(), exception.getDetails());
        return new ResponseEntity<>(body, exception.getStatus());
    }

    /** 없는 주소 → 404 NOT_FOUND */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException exception) {
        ErrorResponse body = new ErrorResponse("NOT_FOUND", NOT_FOUND_MESSAGE, null, null);
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }

    /**
     * Service가 던진 ResponseStatusException.
     * 404 → NOT_FOUND, 403 → FORBIDDEN_ACTION(reason은 details.reason), 그 밖에는 reason을 code로 쓴다.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException exception) {
        int status = exception.getStatusCode().value();
        String reason = exception.getReason();

        if (status == HttpStatus.NOT_FOUND.value()) {
            ErrorResponse body = new ErrorResponse("NOT_FOUND", NOT_FOUND_MESSAGE, null, null);
            return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
        }

        if (status == HttpStatus.FORBIDDEN.value()) {
            if (reason == null) {
                reason = "NO_PERMISSION";
            }
            Map<String, Object> details = new HashMap<>();
            details.put("reason", reason);
            ErrorResponse body = new ErrorResponse("FORBIDDEN_ACTION", forbiddenMessage(reason), null, details);
            return new ResponseEntity<>(body, HttpStatus.FORBIDDEN);
        }

        ErrorResponse body = new ErrorResponse(reason, "요청을 처리할 수 없어요", null, null);
        return new ResponseEntity<>(body, exception.getStatusCode());
    }

    private String forbiddenMessage(String reason) {
        if (reason.equals("PROJECT_NOT_ACTIVE")) {
            return "진행 중인 프로젝트에서만 할 수 있어요";
        }
        if (reason.equals("INVALID_TRANSITION")) {
            return "지금 업무 상태에서는 할 수 없어요";
        }
        return "이 작업을 할 권한이 없어요";
    }
}
