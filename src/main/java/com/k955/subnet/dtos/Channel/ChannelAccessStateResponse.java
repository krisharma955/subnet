package com.k955.subnet.dtos.Channel;

import com.k955.subnet.enums.Channel.Type;
import com.k955.subnet.enums.ChannelJoinRequest.Status;

import java.util.UUID;

public record ChannelAccessStateResponse(
        UUID channelId,
        Type channelType,
        boolean isMember,
        Status joinRequestStatus,
        UUID joinRequestId,
        boolean canJoin,
        boolean canRequestAccess
) {
}
