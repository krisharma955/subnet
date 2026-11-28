package com.k955.subnet.mapper;

import com.k955.subnet.dtos.PinnedMessage.PinnedMessageResponse;
import com.k955.subnet.entity.PinnedMessage;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PinnedMessageMapper {

    PinnedMessageResponse toPinnedMessageResponse(PinnedMessage pinnedMessage);

}
