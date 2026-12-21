package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.dtos.Message.ParentMessageResponse;
import com.k955.subnet.dtos.Message.MentionedUserResponse;
import com.k955.subnet.entity.Message;
import com.k955.subnet.entity.MessageMention;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MessageMapper {

    MessageResponse toMessageResponse(Message message);

    ParentMessageResponse toParentMessageResponse(Message message);

    default MentionedUserResponse toMentionedUserResponse(MessageMention mention) {
        return new MentionedUserResponse(
                mention.getMentionedUser().getId(),
                mention.getMentionedUser().getUserProfile().getUsername(),
                mention.getMentionedUser().getName(),
                mention.getMentionedUser().getUserProfile().getAvatarKey(),
                mention.getMentionedUser().getUserProfile().getAvatarSeed()
        );
    }

}
