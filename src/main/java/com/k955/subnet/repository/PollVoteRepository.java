package com.k955.subnet.repository;

import com.k955.subnet.entity.PollVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PollVoteRepository extends JpaRepository<PollVote, UUID> {

    List<PollVote> findAllByUserIdAndPollOptionPollId(UUID userId, UUID pollId);

    Optional<PollVote> findByUserIdAndPollOptionPollId(UUID userId, UUID pollId);

}
