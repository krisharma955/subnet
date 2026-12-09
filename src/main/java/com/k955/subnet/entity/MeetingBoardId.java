package com.k955.subnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class MeetingBoardId implements Serializable {

    @Column(name = "meeting_id")
    private UUID meetingId;

    @Column(name = "board_id")
    private UUID boardId;
}
