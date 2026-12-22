package com.k955.subnet.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ExceptionResponseFactory responseFactory;

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ExceptionResponse> handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ExceptionResponse> handleBadRequest(BadRequestException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ExceptionResponse> handleForbidden(ForbiddenException exception, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(ClerkAuthException.class)
    public ResponseEntity<ExceptionResponse> handleClerkAuth(ClerkAuthException exception, HttpServletRequest request) {
        return respond(exception.getStatus(), exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ExceptionResponse> handleConflict(ConflictException exception, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(PayloadTooLargeException.class)
    public ResponseEntity<ExceptionResponse> handlePayloadTooLarge(PayloadTooLargeException exception, HttpServletRequest request) {
        return respond(HttpStatus.PAYLOAD_TOO_LARGE, exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ExceptionResponse> handleExternalService(ExternalServiceException exception, HttpServletRequest request) {
        return respond(exception.getStatus(), exception.getCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionResponse> handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<ExceptionResponse.ErrorDetail> details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ExceptionResponse.ErrorDetail(
                        error.getField(),
                        normalizeConstraintCode(error.getCodes() == null || error.getCodes().length == 0 ? null : error.getCodes()[0]),
                        error.getDefaultMessage() == null ? "The value is invalid." : error.getDefaultMessage()
                ))
                .sorted(Comparator.comparing(ExceptionResponse.ErrorDetail::field))
                .toList();
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Some fields need attention.", request, details);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ExceptionResponse> handleMethodValidation(HandlerMethodValidationException exception, HttpServletRequest request) {
        List<ExceptionResponse.ErrorDetail> details = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(error -> new ExceptionResponse.ErrorDetail(
                        result.getMethodParameter().getParameterName() == null
                                ? "argument[" + result.getMethodParameter().getParameterIndex() + "]"
                                : result.getMethodParameter().getParameterName(),
                        normalizeConstraintCode(error.getCodes() == null || error.getCodes().length == 0 ? null : error.getCodes()[0]),
                        error.getDefaultMessage() == null ? "The value is invalid." : error.getDefaultMessage()
                )))
                .sorted(Comparator.comparing((ExceptionResponse.ErrorDetail detail) -> detail.field() == null ? "" : detail.field()))
                .toList();
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Some fields need attention.", request, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ExceptionResponse> handleConstraintViolation(ConstraintViolationException exception, HttpServletRequest request) {
        List<ExceptionResponse.ErrorDetail> details = exception.getConstraintViolations().stream()
                .map(violation -> new ExceptionResponse.ErrorDetail(
                        violation.getPropertyPath().toString(),
                        normalizeConstraintCode(violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()),
                        violation.getMessage()
                ))
                .sorted(Comparator.comparing(ExceptionResponse.ErrorDetail::field))
                .toList();
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Some fields need attention.", request, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionResponse> handleUnreadableBody(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST_BODY,
                "The request body is missing or has an invalid format.", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ExceptionResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        String field = exception.getName();
        List<ExceptionResponse.ErrorDetail> details = List.of(new ExceptionResponse.ErrorDetail(
                field, "INVALID_FORMAT", "The supplied value has an invalid format."
        ));
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER,
                "One or more request parameters have an invalid format.", request, details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ExceptionResponse> handleMissingParameter(MissingServletRequestParameterException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER,
                "A required request parameter is missing.", request,
                List.of(new ExceptionResponse.ErrorDetail(exception.getParameterName(), "REQUIRED", "This parameter is required.")));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ExceptionResponse> handleMissingPart(MissingServletRequestPartException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST_BODY,
                "A required upload part is missing.", request,
                List.of(new ExceptionResponse.ErrorDetail(exception.getRequestPartName(), "REQUIRED", "This upload part is required.")));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ExceptionResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED,
                "This HTTP method is not supported for the requested endpoint.", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ExceptionResponse> handleMediaType(HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "The request content type is not supported by this endpoint.", request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ExceptionResponse> handleMaxUpload(MaxUploadSizeExceededException exception, HttpServletRequest request) {
        return respond(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCode.PAYLOAD_TOO_LARGE,
                "The uploaded file or request is larger than the allowed limit.", request);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ExceptionResponse> handleMultipart(MultipartException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST_BODY,
                "The uploaded file request could not be read. Check the multipart form fields and try again.", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ExceptionResponse> handleNoResource(NoResourceFoundException exception, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ErrorCode.INVALID_PARAMETER, "The requested endpoint was not found.", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionResponse> handleDataConflict(DataIntegrityViolationException exception, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, ErrorCode.DATA_CONFLICT,
                "This change conflicts with the current data. Refresh and try again.", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ExceptionResponse> handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED,
                "You do not have permission to perform this action.", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ExceptionResponse> handleAuthentication(AuthenticationException exception, HttpServletRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, ErrorCode.AUTHENTICATION_REQUIRED,
                "Sign in to continue.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unhandled request failure: method={}, path={}, traceId={}",
                request.getMethod(), request.getServletPath(), traceId(request), exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                "Something went wrong. Try again later or contact support with the request ID.", request);
    }

    private ResponseEntity<ExceptionResponse> respond(HttpStatus status, ErrorCode code, String message, HttpServletRequest request) {
        return respond(status, code, message, request, List.of());
    }

    private ResponseEntity<ExceptionResponse> respond(
            HttpStatus status, ErrorCode code, String message, HttpServletRequest request,
            List<ExceptionResponse.ErrorDetail> details
    ) {
        if (status.is5xxServerError()) {
            log.error("Request failed: status={}, code={}, path={}, traceId={}", status.value(), code,
                    request.getServletPath(), traceId(request));
        } else if (status.is4xxClientError() && status != HttpStatus.BAD_REQUEST) {
            log.warn("Request rejected: status={}, code={}, path={}, traceId={}", status.value(), code,
                    request.getServletPath(), traceId(request));
        } else {
            log.debug("Request rejected: status={}, code={}, path={}, traceId={}", status.value(), code,
                    request.getServletPath(), traceId(request));
        }
        ExceptionResponse response = responseFactory.create(status, code, message, request, details);
        return ResponseEntity.status(status).body(response);
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(ExceptionResponseFactory.TRACE_ID_ATTRIBUTE);
        return value == null ? null : value.toString();
    }

    private String normalizeConstraintCode(String value) {
        if (value == null || value.isBlank()) return "INVALID_VALUE";
        int separator = value.indexOf('.');
        return (separator < 0 ? value : value.substring(0, separator)).toUpperCase(Locale.ROOT);
    }
}
