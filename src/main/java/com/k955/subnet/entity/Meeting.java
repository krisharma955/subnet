package com.k955.subnet.entity;

import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "meetings")
public class Meeting {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    Workspace workspace;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calendar_event_id", unique = true)
    CalendarEvent calendarEvent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "host_id", nullable = false)
    User host;

    @Column(nullable = false, length = 150)
    String title;

    @Column(columnDefinition = "TEXT")
    String description;

    @Column(name = "room_name", nullable = false, unique = true, length = 150)
    String roomName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    MeetingStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "meeting_type", nullable = false, length = 30)
    MeetingType meetingType;

    @Column(name = "scheduled_at")
    Instant scheduledAt;

    @Column(name = "started_at")
    Instant startedAt;

    @Column(name = "ended_at")
    Instant endedAt;

    @Builder.Default
    @Column(name = "board_enabled", nullable = false)
    Boolean boardEnabled = true;

    @Builder.Default
    @Column(name = "screen_sharing_enabled", nullable = false)
    Boolean screenSharingEnabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
