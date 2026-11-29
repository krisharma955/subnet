package com.k955.subnet.mapper;

import com.k955.subnet.dtos.PollVote.PollVoteResponse;
import com.k955.subnet.entity.PollVote;
import org.mapstruct.Mapper;

import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface PollVoteMapper {

    default PollVoteResponse toPollVoteResponse(UUID pollId, List<PollVote> votes) {
        List<UUID> selectedOptionIds = votes.stream()
                .map(vote -> vote.getPollOption().getId())
                .toList();

        return new PollVoteResponse(pollId, selectedOptionIds);
    }

}
