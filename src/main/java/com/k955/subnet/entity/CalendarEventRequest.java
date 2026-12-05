package com.k955.subnet.entity;

import com.k955.subnet.enums.Calendar.RequestStatus;
import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;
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
@Table(name = "calendar_event_request")
public class CalendarEventRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calendar_event_id", unique = true)
    CalendarEvent calendarEvent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_id", nullable = false)
    User requestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id") //pending request hasn't been reviewed
    User reviewedBy;

    @Column(nullable = false)
    String title;

    @Column(columnDefinition = "TEXT")
    String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Type type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    User assignedTo;

    @Column(nullable = false)
    Instant startAt;

    @Column(nullable = false)
    Instant endAt;

    @Builder.Default
    @Column(nullable = false)
    boolean allDay = false;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    RequestStatus requestStatus = RequestStatus.PENDING;

    @Column(length = 500)
    String reviewComment;

    Instant reviewedAt;

    @Column(nullable = false, updatable = false)
    Instant createdAt;

    @Column(nullable = false)
    Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if(createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

}
