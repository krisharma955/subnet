package com.k955.subnet.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ConflictException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ExternalServiceException;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.PayloadTooLargeException;
import com.k955.subnet.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApiStompErrorHandler extends StompSubProtocolErrorHandler {

    private final ObjectMapper objectMapper;

    @Override
    protected Message<byte[]> handleInternal(
            StompHeaderAccessor errorHeaderAccessor,
            byte[] errorPayload,
            Throwable exception,
            StompHeaderAccessor clientHeaderAccessor
    ) {
        StompFailure failure = resolve(exception);
        if (failure.status().is5xxServerError()) {
            log.error("WebSocket command failed: code={}, traceId={}", failure.code(), failure.traceId(), exception);
        } else {
            log.debug("WebSocket command rejected: status={}, code={}, traceId={}",
                    failure.status().value(), failure.code(), failure.traceId());
        }
        errorHeaderAccessor.setMessage(failure.message());
        errorHeaderAccessor.setContentType(MimeTypeUtils.APPLICATION_JSON);
        try {
            return MessageBuilder.createMessage(objectMapper.writeValueAsBytes(failure), errorHeaderAccessor.getMessageHeaders());
        } catch (JsonProcessingException serializationException) {
            log.error("Could not serialize WebSocket error response", serializationException);
            return super.handleInternal(errorHeaderAccessor, errorPayload, exception, clientHeaderAccessor);
        }
    }

    private StompFailure resolve(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof BadRequestException value) return failure(HttpStatus.BAD_REQUEST, value.getCode(), value.getMessage());
            if (current instanceof ForbiddenException value) return failure(HttpStatus.FORBIDDEN, value.getCode(), value.getMessage());
            if (current instanceof ResourceNotFoundException value) return failure(HttpStatus.NOT_FOUND, value.getCode(), value.getMessage());
            if (current instanceof ConflictException value) return failure(HttpStatus.CONFLICT, value.getCode(), value.getMessage());
            if (current instanceof PayloadTooLargeException value) return failure(HttpStatus.PAYLOAD_TOO_LARGE, value.getCode(), value.getMessage());
            if (current instanceof ExternalServiceException value) return failure(value.getStatus(), value.getCode(), value.getMessage());
            current = current.getCause();
        }
        if (exception instanceof MessageDeliveryException) {
            String message = exception.getMessage() == null ? "" : exception.getMessage();
            if (message.startsWith("Unauthenticated") || message.startsWith("Missing or invalid Authorization")) {
                return failure(HttpStatus.UNAUTHORIZED, ErrorCode.AUTHENTICATION_REQUIRED, "Sign in again to use chat.");
            }
            if (message.startsWith("Access denied")) {
                return failure(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED, "You do not have access to this channel.");
            }
            return failure(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER, "The chat command or destination is invalid.");
        }
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.WEBSOCKET_COMMAND_FAILED,
                "The chat action could not be completed. Try again later.");
    }

    private StompFailure failure(HttpStatus status, ErrorCode code, String message) {
        return new StompFailure(status.value(), code, message, UUID.randomUUID().toString(), Instant.now());
    }

    public record StompFailure(int status, ErrorCode code, String message, String traceId, Instant timestamp) {
    }
}
