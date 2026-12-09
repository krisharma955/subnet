package com.k955.subnet.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "meeting_boards")
public class MeetingBoard {

    @EmbeddedId
    MeetingBoardId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("meetingId")
    @JoinColumn(name = "meeting_id", nullable = false)
    Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("boardId")
    @JoinColumn(name = "board_id", nullable = false)
    WorkspaceBoard board;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attached_by")
    User attachedBy;

    @Column(name = "attached_at", nullable = false, updatable = false)
    Instant attachedAt;

    @PrePersist
    protected void onCreate() {
        if (attachedAt == null) attachedAt = Instant.now();
    }
}
