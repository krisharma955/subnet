package com.k955.subnet.controller;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import com.k955.subnet.service.MessageAttachmentService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/channels/messages")
@RequiredArgsConstructor
public class MessageAttachmentController {

    private final MessageAttachmentService messageAttachmentService;

    @PostMapping(
            value = "/{messageId}/attachments",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<List<MessageAttachmentResponse>> addAttachments(
            @PathVariable UUID messageId,
            @RequestPart("files")List<MultipartFile> files
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageAttachmentService.addAttachments(messageId, files));
    }

    @GetMapping("/{messageId}/attachments")
    public ResponseEntity<List<MessageAttachmentResponse>> getAllAttachments(@PathVariable UUID messageId) {
        return ResponseEntity.ok(messageAttachmentService.getAllAttachments(messageId));
    }

    @GetMapping("/attachments/{attachmentId}")
    public ResponseEntity<MessageAttachmentResponse> getAttachmentById(@PathVariable UUID attachmentId) {
        return ResponseEntity.ok(messageAttachmentService.getAttachmentById(attachmentId));
    }

    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<Void> downloadAttachment(@PathVariable UUID attachmentId, HttpServletResponse response) {
        messageAttachmentService.downloadAttachment(attachmentId, response);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/attachments/{attachmentId}")
    public ResponseEntity<Void> deleteAttachmentById(@PathVariable UUID attachmentId) {
        messageAttachmentService.deleteAttachmentById(attachmentId);
        return ResponseEntity.noContent().build();
    }

}
