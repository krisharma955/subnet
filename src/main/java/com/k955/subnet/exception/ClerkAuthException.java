package com.k955.subnet.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ClerkAuthException extends RuntimeException {

    private final HttpStatus status;
    private final ErrorCode code;

    public ClerkAuthException(HttpStatus status, ErrorCode code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

}
