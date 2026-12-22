package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.entity.Message;
import com.k955.subnet.entity.MessageAttachment;
import com.k955.subnet.entity.User;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.MessageAttachmentMapper;
import com.k955.subnet.repository.ChannelMemberRepository;
import com.k955.subnet.repository.MessageAttachmentRepository;
import com.k955.subnet.repository.MessageRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.MessageAttachmentService;
import com.k955.subnet.service.S3StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageAttachmentServiceImpl implements MessageAttachmentService {

    private final S3StorageService s3StorageService;
    private final MessageAttachmentRepository messageAttachmentRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final MessageAttachmentMapper messageAttachmentMapper;
    private final JwtAuthUtil jwtAuthUtil;
    private final ChatEventPublisher chatEventPublisher;

    @Override
    @Transactional
    public List<MessageAttachmentResponse> addAttachments(UUID messageId, List<MultipartFile> files) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "Your request can't be loaded at the moment. Try Later!"
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        if(!message.getSender().getId().equals(userId)) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED, "You can only add attachments to your own messages.");
        }

        if (files == null || files.isEmpty()) {
            throw new BadRequestException(ErrorCode.INVALID_REQUEST_BODY, "Choose at least one file to upload.");
        }

        List<MessageAttachment> messageAttachmentList = new ArrayList<>();

        List<String> uploadedKeys = new ArrayList<>();

        try {
            for(MultipartFile file : files) {
                String objectKey = s3StorageService.uploadFile(file, "message-attachments/" + messageId);

                uploadedKeys.add(objectKey);

                String storedFileName = objectKey.substring(objectKey.lastIndexOf('/') + 1);

                MessageAttachment messageAttachment = MessageAttachment.builder()
                        .message(message)
                        .uploadedBy(user)
                        .originalFileName(file.getOriginalFilename())
                        .storedFileName(storedFileName)
                        .objectKey(objectKey)
                        .contentType(file.getContentType())
                        .fileSize(file.getSize())
                        .build();
                messageAttachmentList.add(messageAttachment);
            }

            List<MessageAttachment> savedAttachments = messageAttachmentRepository.saveAllAndFlush(messageAttachmentList);

            List<MessageAttachmentResponse> responses = savedAttachments.stream()
                    .map(messageAttachmentMapper::toMessageAttachmentResponse)
                    .toList();
            chatEventPublisher.publish(ChatMessageEvent.Type.ATTACHMENT_ADDED, message.getChannel().getId(), messageId, userId, responses);
            return responses;

        } catch (Exception e) {
            uploadedKeys.forEach(key -> {
                try {
                    s3StorageService.deleteFile(key);
                } catch (RuntimeException cleanupException) {
                    log.error("Failed to clean up R2 object: {}", key, cleanupException);
                }
            });

            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageAttachmentResponse> getAllAttachments(UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "Your request can't be loaded at the moment. Try Later!"
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        return messageAttachmentRepository.findAllByMessageId(messageId)
                .stream()
                .map(messageAttachmentMapper::toMessageAttachmentResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MessageAttachmentResponse getAttachmentById(UUID attachmentId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        MessageAttachment messageAttachment = messageAttachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ATTACHMENT_NOT_FOUND, "Your request can't be processed at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(messageAttachment.getMessage().getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        return messageAttachmentMapper.toMessageAttachmentResponse(messageAttachment);
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<InputStreamResource> downloadAttachment(UUID attachmentId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        MessageAttachment messageAttachment = messageAttachmentRepository
                .findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ATTACHMENT_NOT_FOUND, "Attachment not found."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(messageAttachment.getMessage().getChannel().getId(), userId);

        if (!isChannelMember) {
            throw new ForbiddenException(
                    ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel."
            );
        }

        var inputStream = s3StorageService.downloadFile(
                messageAttachment.getObjectKey()
        );

        InputStreamResource resource = new InputStreamResource(inputStream);

        String fileName = messageAttachment.getOriginalFileName();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        messageAttachment.getContentType() != null
                                ? messageAttachment.getContentType()
                                : MediaType.APPLICATION_OCTET_STREAM_VALUE
                ))
                .contentLength(inputStream.response().contentLength())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(fileName, StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(resource);
    }

    @Override
    @Transactional
    public void deleteAttachmentById(UUID attachmentId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        MessageAttachment messageAttachment = messageAttachmentRepository
                .findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ATTACHMENT_NOT_FOUND, "Attachment not found."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(messageAttachment.getMessage().getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        if (!messageAttachment.getUploadedBy().getId().equals(userId)) {
            throw new ForbiddenException(
                    ErrorCode.ACCESS_DENIED, "Only the user who uploaded this attachment can delete it."
            );
        }

        String objectKey = messageAttachment.getObjectKey();
        UUID channelId = messageAttachment.getMessage().getChannel().getId();
        UUID messageId = messageAttachment.getMessage().getId();
        UUID actorId = userId;
        MessageAttachmentResponse response = messageAttachmentMapper.toMessageAttachmentResponse(messageAttachment);

        s3StorageService.deleteFile(objectKey);

        messageAttachmentRepository.delete(messageAttachment);
        chatEventPublisher.publish(ChatMessageEvent.Type.ATTACHMENT_REMOVED, channelId, messageId, actorId, response);
    }

}
