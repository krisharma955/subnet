package com.k955.subnet.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ExternalServiceException extends RuntimeException {
    private final ErrorCode code;
    private final HttpStatus status;

    public ExternalServiceException(ErrorCode code, String message) {
        this(code, HttpStatus.BAD_GATEWAY, message, null);
    }

    public ExternalServiceException(ErrorCode code, HttpStatus status, String message) {
        this(code, status, message, null);
    }

    public ExternalServiceException(ErrorCode code, HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.status = status;
    }
}
