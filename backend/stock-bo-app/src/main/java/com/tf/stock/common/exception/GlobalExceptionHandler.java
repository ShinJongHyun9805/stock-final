package com.tf.stock.common.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 존재하지 않는 리소스 요청을 404 응답으로 변환한다.
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException exception) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of(404, "NOT_FOUND", exception.getMessage()));
    }

    /**
     * 중복 리소스 요청을 409 응답으로 변환한다.
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateResource(DuplicateResourceException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of(409, "DUPLICATE_RESOURCE", exception.getMessage()));
    }

    /**
     * 외부 기준으로 유효하지 않은 리소스 요청을 400 응답으로 변환한다.
     */
    @ExceptionHandler(InvalidResourceException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidResource(InvalidResourceException exception) {
        return ResponseEntity
                .badRequest()
                .body(ApiErrorResponse.of(400, "INVALID_RESOURCE", exception.getMessage()));
    }

    /**
     * 로그인 실패를 401 응답으로 변환한다.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException exception) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of(401, "AUTHENTICATION_FAILED", "아이디 또는 비밀번호가 올바르지 않습니다."));
    }

    /**
     * Bean Validation 실패를 400 응답으로 변환한다.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Validation failed");

        return ResponseEntity
                .badRequest()
                .body(ApiErrorResponse.of(400, "VALIDATION_FAILED", message));
    }

    /**
     * PathVariable, RequestParam 타입 변환 실패를 400 응답으로 변환한다.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        String message = exception.getName() + ": 요청 값의 형식이 올바르지 않습니다.";
        return ResponseEntity
                .badRequest()
                .body(ApiErrorResponse.of(400, "TYPE_MISMATCH", message));
    }

    /**
     * JSON 본문 파싱 실패를 400 응답으로 변환한다.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        return ResponseEntity
                .badRequest()
                .body(ApiErrorResponse.of(400, "INVALID_REQUEST_BODY", "요청 본문 형식이 올바르지 않습니다."));
    }

    /**
     * Method parameter validation 실패를 400 응답으로 변환한다.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .orElse("Validation failed");

        return ResponseEntity
                .badRequest()
                .body(ApiErrorResponse.of(400, "VALIDATION_FAILED", message));
    }

    /**
     * 처리되지 않은 서버 오류를 공통 500 응답으로 변환한다.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        log.error("Unhandled exception", exception);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.of(500, "INTERNAL_SERVER_ERROR", "서버 처리 중 오류가 발생했습니다."));
    }
}
