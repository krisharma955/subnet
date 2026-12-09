package com.k955.subnet.exception;

import lombok.Getter;

@Getter
public class PayloadTooLargeException extends RuntimeException {
    private final ErrorCode code;

    public PayloadTooLargeException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }
}
