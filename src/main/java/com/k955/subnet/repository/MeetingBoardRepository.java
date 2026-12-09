package com.k955.subnet.repository;

import com.k955.subnet.entity.MeetingBoard;
import com.k955.subnet.entity.MeetingBoardId;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MeetingBoardRepository extends JpaRepository<MeetingBoard, MeetingBoardId> {

    boolean existsByMeetingIdAndBoardId(UUID meetingId, UUID boardId);

    @Query("SELECT mb FROM MeetingBoard mb JOIN FETCH mb.board b JOIN FETCH b.createdBy WHERE mb.meeting.id = :meetingId ORDER BY mb.attachedAt ASC")
    List<MeetingBoard> findAllByMeetingIdWithBoard(@Param("meetingId") UUID meetingId);

    void deleteByMeetingIdAndBoardId(UUID meetingId, UUID boardId);

    @Query("SELECT CASE WHEN COUNT(mb) > 0 THEN true ELSE false END FROM MeetingBoard mb WHERE mb.board.id = :boardId AND mb.meeting.status = :status")
    boolean existsByBoardIdAndMeetingStatus(@Param("boardId") UUID boardId, @Param("status") MeetingStatus status);

    void deleteAllByBoardId(UUID boardId);
}
