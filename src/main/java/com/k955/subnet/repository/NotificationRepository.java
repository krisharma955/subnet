package com.k955.subnet.repository;

import com.k955.subnet.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID>, JpaSpecificationExecutor<Notification> {

    List<Notification> findAllByRecipientId(UUID userId);

    @Query("""
        DELETE FROM Notification n
        WHERE n.recipient.id = :userId
    """)
    void deleteAllByRecipientId(UUID userId);

    long countByRecipientIdAndIsReadFalse(UUID recipientId);

}
