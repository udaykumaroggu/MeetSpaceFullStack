package com.meetspace.exception;

import com.meetspace.config.RequestIdFilter;
import com.meetspace.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiError> forbidden(Exception error, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to access this resource.", request, Map.of());
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> api(ApiException error, HttpServletRequest request) {
        return respond(error.status(), error.code(), error.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException error, HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        error.getBindingResult().getFieldErrors().forEach(field ->
                fields.putIfAbsent(field.getField(), field.getDefaultMessage() == null ? "Invalid value" : field.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> constraint(ConstraintViolationException error, HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        error.getConstraintViolations().forEach(v -> fields.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return respond(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, fields);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> malformed(HttpMessageNotReadableException error, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_JSON", "Malformed JSON, unsupported field or invalid value type.", request, Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> parameter(MethodArgumentTypeMismatchException error, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", "Invalid value for '" + error.getName() + "'.", request, Map.of());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiError> missingHeader(MissingRequestHeaderException error, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "MISSING_HEADER", "Required header '" + error.getHeaderName() + "' is missing.", request, Map.of());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, PessimisticLockingFailureException.class})
    public ResponseEntity<ApiError> concurrency(Exception error, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, "CONCURRENT_CHANGE", "The resource changed or is busy. Refresh and retry.", request, Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrity(DataIntegrityViolationException error, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, "DATA_CONFLICT", "The change violates a database constraint. Refresh and retry if appropriate.", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> fallback(Exception error, HttpServletRequest request) {
        if (error instanceof ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            HttpStatus standard = HttpStatus.resolve(status.value());
            String reason = standard == null ? "HTTP request failed." : standard.getReasonPhrase() + ".";
            ResponseEntity<ApiError> result = respond(status, "HTTP_" + status.value(), reason, request, Map.of());
            return ResponseEntity.status(status).headers(springError.getHeaders()).body(result.getBody());
        }
        LOG.error("Unexpected request failure, requestId={}, path={}",
                request.getAttribute(RequestIdFilter.ATTRIBUTE), request.getRequestURI(), error);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.", request, Map.of());
    }

    private ResponseEntity<ApiError> respond(HttpStatusCode status, String code, String message,
                                            HttpServletRequest request, Map<String, String> fieldErrors) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE);
        var response = ResponseEntity.status(status).cacheControl(CacheControl.noStore());
        if (status.value() == 401) response.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        if (status.value() == 429) response.header(HttpHeaders.RETRY_AFTER, "60");
        return response.body(new ApiError(Instant.now(), status.value(), code, message,
                request.getRequestURI(), id == null ? "unavailable" : id.toString(), fieldErrors));
    }
}
