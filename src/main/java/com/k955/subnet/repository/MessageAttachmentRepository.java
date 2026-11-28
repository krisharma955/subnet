package com.k955.subnet.repository;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import com.k955.subnet.entity.MessageAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageAttachmentRepository extends JpaRepository<MessageAttachment, UUID> {

    List<MessageAttachment> findAllByMessageId(UUID messageId);

}
