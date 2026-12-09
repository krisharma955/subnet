package com.k955.subnet.entity;

import com.k955.subnet.enums.MeetingReminderDelivery.Status;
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
@Table(
        name = "meeting_reminder_deliveries",
        uniqueConstraints = @UniqueConstraint(
                        name = "uk_meeting_reminder_recipient_offset",
                        columnNames = {"meeting_id", "recipient_id", "reminder_offset_minutes"}
        )
)
public class MeetingReminderDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", nullable = false)
    Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    User recipient;

    @Builder.Default
    @Column(nullable = false, name = "reminder_offset_minutes")
    int reminderOffsetMinutes = 10;

    @Column(nullable = false)
    Instant scheduledAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Status status = Status.PENDING;

    @Builder.Default
    @Column(nullable = false)
    int attempts = 0;

    @Column(columnDefinition = "TEXT")
    String lastError;

    Instant sentAt;

    @Column(nullable = false, updatable = false)
    Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if(createdAt == null) createdAt = Instant.now();
    }

}
