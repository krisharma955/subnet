package com.k955.subnet.dtos.Message;

import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateMessageRequest(
        @Size(max = 10000, message = "Message content cannot exceed 10,000 characters.")
        String content,
        @Size(max = 100, message = "A message cannot mention more than 100 users.")
        List<String> mentions
) {
}
