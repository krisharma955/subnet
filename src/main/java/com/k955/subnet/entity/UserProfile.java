package com.k955.subnet.entity;

import com.k955.subnet.enums.UserProfile.AvatarType;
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
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    User user;

    @Column(nullable = false, unique = true, length = 100)
    String username;

    @Column(nullable = false, columnDefinition = "TEXT")
    String bio;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    AvatarType avatarType = AvatarType.GENERATED;

    @Column(length = 500)
    String avatarKey; //for custom avatar

    @Column(length = 500)
    String avatarSeed; //for generated avatar

    @Column(length = 500)
    String bannerKey;

    @Column(length = 225)
    String website;

    @Column(length = 225)
    String location;

    @Column(length = 100)
    String customStatus;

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
