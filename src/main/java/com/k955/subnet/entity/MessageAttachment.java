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
@Table(name = "message_attachments")
public class MessageAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    Message message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    User uploadedBy;

    @Column(nullable = false)
    String originalFileName;

    @Column(nullable = false, unique = true)
    String storedFileName;

    @Column(nullable = false, unique = true, updatable = false)
    String objectKey;

    @Column(nullable = false)
    String contentType;

    @Column(nullable = false)
    Long fileSize; //bytes

    @Column(nullable = false, updatable = false)
    Instant uploadedAt;

    @PrePersist
    protected void onUpload() {
        if(uploadedAt == null) uploadedAt = Instant.now();
    }

}
