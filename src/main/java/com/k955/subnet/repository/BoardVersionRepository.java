package com.k955.subnet.repository;

import com.k955.subnet.entity.BoardVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardVersionRepository extends JpaRepository<BoardVersion, UUID> {

    Page<BoardVersion> findAllByBoardIdOrderByRevisionDesc(UUID boardId, Pageable pageable);

    Optional<BoardVersion> findByIdAndBoardId(UUID id, UUID boardId);

    Optional<BoardVersion> findByBoardIdAndRevision(UUID boardId, Long revision);
}
