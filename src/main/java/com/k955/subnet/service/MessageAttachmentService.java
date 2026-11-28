package com.k955.subnet.service;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MessageAttachmentService {

    List<MessageAttachmentResponse> addAttachments(UUID messageId, List<MultipartFile> files);

    List<MessageAttachmentResponse> getAllAttachments(UUID messageId);

    MessageAttachmentResponse getAttachmentById(UUID attachmentId);

    void downloadAttachment(UUID attachmentId, HttpServletResponse response);

    void deleteAttachmentById(UUID attachmentId);

}
