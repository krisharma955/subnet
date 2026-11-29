package com.k955.subnet.dtos.PollVote;

import java.util.List;
import java.util.UUID;

public record PollVoteResponse(
        UUID pollId,
        List<UUID> selectedOptionIds
) {
}
