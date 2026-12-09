package com.k955.subnet.exception;

import lombok.Getter;

@Getter
public class ExternalServiceException extends RuntimeException {
    private final ErrorCode code;

    public ExternalServiceException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }
}
