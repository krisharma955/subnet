package com.k955.subnet.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ExceptionResponseFactory {

    public static final String TRACE_ID_ATTRIBUTE = ExceptionResponseFactory.class.getName() + ".traceId";

    public ExceptionResponse create(HttpStatus status, ErrorCode code, String message, HttpServletRequest request) {
        return create(status, code, message, request, List.of());
    }

    public ExceptionResponse create(
            HttpStatus status,
            ErrorCode code,
            String message,
            HttpServletRequest request,
            List<ExceptionResponse.ErrorDetail> details
    ) {
        Object traceId = request.getAttribute(TRACE_ID_ATTRIBUTE);
        return new ExceptionResponse(
                status,
                status.value(),
                code,
                message,
                request.getServletPath(),
                Instant.now(),
                traceId == null ? null : traceId.toString(),
                details
        );
    }
}
