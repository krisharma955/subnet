package com.k955.subnet.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

public record ExceptionResponse(
        HttpStatus status,
        int statusCode,
        ErrorCode code,
        String message,
        String path,
        Instant timestamp,
        String traceId,
        List<ErrorDetail> details
) {
    public ExceptionResponse(HttpStatus status, ErrorCode code, String message, String path, Instant timestamp) {
        this(status, status.value(), code, message, path, timestamp, null, List.of());
    }

    public record ErrorDetail(String field, String code, String message) {
    }
}
