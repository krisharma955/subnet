package com.k955.subnet.dtos.Poll;

import java.util.UUID;

public record PollOptionResponse(
        UUID id,
        String optionText
) {
}
