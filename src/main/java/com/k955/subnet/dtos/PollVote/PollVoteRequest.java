package com.k955.subnet.dtos.PollVote;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record PollVoteRequest(

        @NotEmpty
        List<UUID> optionIds

) {
}
