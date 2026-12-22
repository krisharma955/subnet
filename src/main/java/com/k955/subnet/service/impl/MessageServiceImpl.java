package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Message.MessageRequest;
import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.dtos.Message.UpdateMessageRequest;
import com.k955.subnet.dtos.MessageReaction.MessageReactionRequest;
import com.k955.subnet.dtos.MessageReaction.MessageReactionResponse;
import com.k955.subnet.entity.*;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.MessageMapper;
import com.k955.subnet.mapper.MessageReactionMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.MessageService;
import com.k955.subnet.service.NotificationService;
import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.enums.Notification.Type;
import com.k955.subnet.specification.MessageSearchSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageMapper messageMapper;
    private final MessageReactionRepository messageReactionRepository;
    private final MessageReactionMapper messageReactionMapper;
    private final MessageMentionRepository messageMentionRepository;
    private final UserProfileRepository userProfileRepository;
    private final NotificationService notificationService;
    private final ChatEventPublisher chatEventPublisher;

    @Override
    @Transactional
    public MessageResponse sendMessage(UUID channelId, MessageRequest messageRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Again!"
                ));
        return persistMessage(channelId, messageRequest, user);
    }

    @Override
    @Transactional
    public MessageResponse sendMessageFromWebSocket(UUID channelId, MessageRequest messageRequest, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        return persistMessage(channelId, messageRequest, user);
    }

    private MessageResponse persistMessage(UUID channelId, MessageRequest messageRequest, User user) {
        UUID userId = user.getId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Again!"
                ));

        Message message = Message.builder()
                .channel(channel)
                .sender(user)
                .content(messageRequest.content())
                .build();
        Message savedMessage = messageRepository.save(message);
        persistMentions(savedMessage, messageRequest.content(), messageRequest.mentions());
        notifyMessageRecipients(savedMessage, user, null);
        MessageResponse response = messageMapper.toMessageResponse(savedMessage);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_CREATED, channelId, savedMessage.getId(), userId, response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageResponse> getChannelMessages(UUID channelId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");

        return messageRepository.findAllByChannelId(channelId, pageable)
                .map(messageMapper::toMessageResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public MessageResponse getMessageById(UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "Message not found."
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");

        return messageMapper.toMessageResponse(message);
    }

    @Override
    @Transactional
    public MessageResponse updateMessageById(UUID messageId, UpdateMessageRequest updateMessageRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return updateMessage(messageId, updateMessageRequest, userId, null);
    }

    @Override
    @Transactional
    public MessageResponse updateMessageFromWebSocket(UUID channelId, UUID messageId, UpdateMessageRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        return updateMessage(messageId, request, user.getId(), channelId);
    }

    private MessageResponse updateMessage(UUID messageId, UpdateMessageRequest updateMessageRequest, UUID userId, UUID expectedChannelId) {

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "Message not found."
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if (expectedChannelId != null && !message.getChannel().getId().equals(expectedChannelId)) throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment.");
        if(!isChannelMember) throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");

        if(!message.getSender().getId().equals(userId)) {
            throw new ForbiddenException(ErrorCode.MESSAGE_EDIT_FORBIDDEN, "Only the message sender can edit this message.");
        }

        boolean contentChanged = updateMessageRequest.content() != null && !updateMessageRequest.content().isBlank();
        if(contentChanged) {
            message.setContent(updateMessageRequest.content());
        }

        if (updateMessageRequest.mentions() != null || contentChanged) {
            List<String> usernames = updateMessageRequest.mentions() == null ? List.of() : updateMessageRequest.mentions();
            replaceMentions(message, message.getContent(), usernames);
        }

        Message savedMessage = messageRepository.save(message);

        MessageResponse response = messageMapper.toMessageResponse(savedMessage);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_UPDATED, message.getChannel().getId(), messageId, userId, response);
        return response;
    }

    @Override
    @Transactional
    public void deleteMessageById(UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        deleteMessage(messageId, userId, null);
    }

    @Override
    @Transactional
    public void deleteMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        deleteMessage(messageId, user.getId(), channelId);
    }

    private void deleteMessage(UUID messageId, UUID userId, UUID expectedChannelId) {

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "Message not found."
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if (expectedChannelId != null && !message.getChannel().getId().equals(expectedChannelId)) throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment.");
        if(!isChannelMember) throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");

        if(!message.getSender().getId().equals(userId)) {
            throw new ForbiddenException(ErrorCode.MESSAGE_DELETE_FORBIDDEN, "Only the message sender can delete this message.");
        }

        UUID channelId = message.getChannel().getId();
        messageRepository.delete(message);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_DELETED, channelId, messageId, userId, null);
    }

    @Override
    @Transactional
    public MessageResponse replyToMessage(UUID messageId, MessageRequest messageRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at this moment. Try Later!"
                ));
        return persistReply(null, messageId, messageRequest, user);
    }

    @Override
    @Transactional
    public MessageResponse replyToMessageFromWebSocket(
            UUID channelId, UUID messageId, MessageRequest messageRequest, String userEmail
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        return persistReply(channelId, messageId, messageRequest, user);
    }

    private MessageResponse persistReply(UUID expectedChannelId, UUID messageId, MessageRequest messageRequest, User user) {
        UUID userId = user.getId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        if (expectedChannelId != null && !message.getChannel().getId().equals(expectedChannelId)) {
            throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment.");
        }

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");
        }

        Channel channel = channelRepository.findById(message.getChannel().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at this moment. Try Later!"
                ));

        if (message.getParentMessage() != null) {
            throw new BadRequestException(
                    ErrorCode.INVALID_PARAMETER, "Replies can only be added to a top-level message."
            );
        }

        Message reply = Message.builder()
                .channel(channel)
                .sender(user)
                .content(messageRequest.content())
                .parentMessage(message)
                .build();
        Message savedReply = messageRepository.save(reply);
        persistMentions(savedReply, messageRequest.content(), messageRequest.mentions());
        notifyMessageRecipients(savedReply, user, message.getSender());
        MessageResponse response = messageMapper.toMessageResponse(savedReply);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_REPLY_CREATED, message.getChannel().getId(), savedReply.getId(), userId, response);
        return response;
    }

    private void persistMentions(Message message, String content, List<String> usernames) {
        if (usernames == null || usernames.isEmpty()) return;
        replaceMentions(message, content, usernames);
    }

    private void notifyMessageRecipients(Message message, User actor, User replyTarget) {
        Map<UUID, User> recipients = new LinkedHashMap<>();
        if (replyTarget != null) recipients.put(replyTarget.getId(), replyTarget);
        message.getMentions().forEach(mention -> recipients.put(mention.getMentionedUser().getId(), mention.getMentionedUser()));
        recipients.remove(actor.getId());

        for (User recipient : recipients.values()) {
            boolean isMention = message.getMentions().stream()
                    .anyMatch(mention -> mention.getMentionedUser().getId().equals(recipient.getId()));
            notificationService.createNotification(
                    recipient,
                    actor,
                    isMention ? Type.MENTION : Type.MESSAGE,
                    isMention ? actor.getName() + " mentioned you" : actor.getName() + " replied to your message",
                    "New activity in #" + message.getChannel().getName(),
                    NotificationReferenceType.MESSAGE,
                    message.getId(),
                    message.getChannel().getWorkspace(),
                    message.getChannel()
            );
        }
    }

    private void replaceMentions(Message message, String content, List<String> usernames) {
        Set<UUID> retainedUserIds = new HashSet<>();
        List<MessageMention> mentions = new ArrayList<>();

        for (String requestedUsername : usernames) {
            if (requestedUsername == null || requestedUsername.isBlank()) {
                throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Mention usernames cannot be blank.");
            }

            String username = requestedUsername.trim();
            if (!containsMention(content, username)) {
                throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Each mentioned username must appear in the message content.");
            }

            User mentionedUser = userProfileRepository.findByUsernameIgnoreCase(username)
                    .map(UserProfile::getUser)
                    .orElseThrow(() -> new BadRequestException(ErrorCode.INVALID_PARAMETER, "One or more mentioned users could not be found."));
            if (!channelMemberRepository.existsByChannelIdAndUserId(message.getChannel().getId(), mentionedUser.getId())) {
                throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Mentioned users must belong to this channel.");
            }
            if (retainedUserIds.add(mentionedUser.getId())) {
                mentions.add(MessageMention.builder().message(message).mentionedUser(mentionedUser).build());
            }
        }

        message.getMentions().clear();
        messageMentionRepository.deleteAllByMessageId(message.getId());
        messageMentionRepository.saveAll(mentions);
        message.getMentions().addAll(mentions);
    }

    private boolean containsMention(String content, String username) {
        String token = "(?<![A-Za-z0-9._%+-])@" + Pattern.quote(username) + "(?![A-Za-z0-9])";
        return Pattern.compile(token, Pattern.CASE_INSENSITIVE).matcher(content).find();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageResponse> getReplies(UUID messageId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this channel.");
        }

        return messageRepository.findAllByParentMessageId(messageId, pageable)
                .map(messageMapper::toMessageResponse);
    }

    @Override
    @Transactional
    public MessageReactionResponse addMessageReaction(UUID messageId, MessageReactionRequest messageReactionRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return addReaction(messageId, messageReactionRequest, userId, null);
    }

    @Override
    @Transactional
    public MessageReactionResponse addMessageReactionFromWebSocket(UUID channelId, UUID messageId, MessageReactionRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        return addReaction(messageId, request, user.getId(), channelId);
    }

    private MessageReactionResponse addReaction(UUID messageId, MessageReactionRequest messageReactionRequest, UUID userId, UUID expectedChannelId) {

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if (expectedChannelId != null && !message.getChannel().getId().equals(expectedChannelId)) throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment.");
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this message.");
        }

        boolean exists = messageReactionRepository.existsByMessageIdAndUserId(messageId, userId);
        if(exists) {
            MessageReaction messageReaction = messageReactionRepository.findByMessageIdAndUserId(messageId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            ErrorCode.MESSAGE_REACTION_NOT_FOUND, "No Message Reaction found!"
                    ));

            boolean changed = !messageReaction.getEmoji().equals(messageReactionRequest.emoji());
            messageReaction.setEmoji(messageReactionRequest.emoji());
            messageReactionRepository.save(messageReaction);
            MessageReactionResponse response = messageReactionMapper.toMessageReactionResponse(messageReaction);
            chatEventPublisher.publish(changed ? ChatMessageEvent.Type.REACTION_UPDATED : ChatMessageEvent.Type.REACTION_ADDED,
                    message.getChannel().getId(), messageId, userId, response);
            return response;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at this moment. Try Later!"
                ));

        MessageReaction messageReaction = MessageReaction.builder()
                .message(message)
                .user(user)
                .emoji(messageReactionRequest.emoji())
                .build();
        MessageReaction saved = messageReactionRepository.save(messageReaction);

        MessageReactionResponse response = messageReactionMapper.toMessageReactionResponse(saved);
        chatEventPublisher.publish(ChatMessageEvent.Type.REACTION_ADDED, message.getChannel().getId(), messageId, userId, response);
        return response;
    }

    @Override
    @Transactional
    public void removeMessageReaction(UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        removeReaction(messageId, userId, null);
    }

    @Override
    @Transactional
    public void removeMessageReactionFromWebSocket(UUID channelId, UUID messageId, String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        removeReaction(messageId, user.getId(), channelId);
    }

    private void removeReaction(UUID messageId, UUID userId, UUID expectedChannelId) {

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if (expectedChannelId != null && !message.getChannel().getId().equals(expectedChannelId)) throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment.");
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this message.");
        }

        MessageReaction messageReaction = messageReactionRepository.findByMessageIdAndUserId(messageId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_REACTION_NOT_FOUND, "No Message Reaction found!"
                ));

        messageReactionRepository.delete(messageReaction);
        chatEventPublisher.publish(ChatMessageEvent.Type.REACTION_REMOVED, message.getChannel().getId(), messageId, userId,
                messageReactionMapper.toMessageReactionResponse(messageReaction));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageReactionResponse> getMessageReactions(UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        boolean isChannelMember = channelMemberRepository
                .existsByChannelIdAndUserId(message.getChannel().getId(), userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this message.");
        }

        return messageReactionMapper.toListOfMessageReactionResponse(
                messageReactionRepository.findAllByMessageId(messageId)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageResponse> searchMessages(
            UUID channelId, String content,
            LocalDateTime startDate, LocalDateTime endDate, Pageable pageable)
    {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.MESSAGE_ACCESS_DENIED, "You do not have access to this message.");
        }

        if (content == null || content.isBlank()) {
            throw new BadRequestException(
                    ErrorCode.INVALID_PARAMETER, "Search query cannot be empty."
            );
        }

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException(
                    ErrorCode.INVALID_PARAMETER, "Start date must be earlier than or equal to end date."
            );
        }

        return messageRepository
                .findAll(MessageSearchSpecification.filterBy(channelId, content, startDate, endDate), pageable)
                .map(messageMapper::toMessageResponse);
    }

}
