package com.k955.subnet.entity;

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
        name = "pinned_messages",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_channel_message", columnNames = {"channel_id", "message_id"}
        )
)
public class PinnedMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    Channel channel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    Message message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pinned_by_id", nullable = false)
    User pinnedBy;

    @Column(nullable = false, updatable = false)
    Instant pinnedAt;

    @PrePersist
    protected void onCreate() {
        if(pinnedAt == null) pinnedAt = Instant.now();
    }

}
