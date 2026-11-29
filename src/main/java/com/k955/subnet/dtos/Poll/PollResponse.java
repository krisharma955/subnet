package com.k955.subnet.dtos.Poll;

import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.enums.Poll.Status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PollResponse(
        UUID id,
        UserProfileResponse createdBy,
        String question,
        Boolean multipleChoice,
        Boolean anonymous,
        Status status,
        List<PollOptionResponse> options,
        Instant createdAt,
        Instant updatedAt
) {
}
