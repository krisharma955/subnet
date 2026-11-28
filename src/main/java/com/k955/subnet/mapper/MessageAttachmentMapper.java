package com.k955.subnet.mapper;

import com.k955.subnet.dtos.MessageAttachment.MessageAttachmentResponse;
import com.k955.subnet.entity.MessageAttachment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MessageAttachmentMapper {

    MessageAttachmentResponse toMessageAttachmentResponse(MessageAttachment messageAttachment);

}
