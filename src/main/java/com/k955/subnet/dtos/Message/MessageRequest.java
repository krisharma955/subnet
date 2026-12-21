package com.k955.subnet.dtos.Message;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record MessageRequest(
        @NotBlank String content,
        List<String> mentions
) {
    public MessageRequest(String content) {
        this(content, List.of());
    }
}
