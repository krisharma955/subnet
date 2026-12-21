package com.k955.subnet.dtos.Message;

import java.util.List;

public record UpdateMessageRequest(
        String content,
        List<String> mentions
) {
}
