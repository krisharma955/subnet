package com.k955.subnet.service;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MessageAttachmentService {

    List<MessageAttachmentResponse> addAttachments(UUID messageId, List<MultipartFile> files);

    List<MessageAttachmentResponse> getAllAttachments(UUID messageId);

    MessageAttachmentResponse getAttachmentById(UUID attachmentId);

    ResponseEntity<InputStreamResource> downloadAttachment(UUID attachmentId);

    void deleteAttachmentById(UUID attachmentId);

}
