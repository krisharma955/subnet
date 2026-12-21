package com.k955.subnet.service;

import com.k955.subnet.dtos.Message.MemberMentionSuggestionResponse;
import com.k955.subnet.dtos.Message.MessageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface MessageMentionService {

    List<MemberMentionSuggestionResponse> searchChannelMembers(UUID channelId, String query);

    Page<MessageResponse> getMyMentions(UUID channelId, Pageable pageable);
}
