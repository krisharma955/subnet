package com.k955.subnet.repository;

import com.k955.subnet.entity.BoardDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardDocumentRepository extends JpaRepository<BoardDocument, UUID> {

    Optional<BoardDocument> findByBoardId(UUID boardId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM BoardDocument d WHERE d.board.id = :boardId")
    Optional<BoardDocument> findByBoardIdForUpdate(@Param("boardId") UUID boardId);
}
