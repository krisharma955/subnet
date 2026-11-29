package com.k955.subnet.repository;

import com.k955.subnet.entity.PollOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PollOptionRepository extends JpaRepository<PollOption, UUID> {

    Optional<PollOption> findByIdAndPollId(UUID optionId, UUID pollId);

}
