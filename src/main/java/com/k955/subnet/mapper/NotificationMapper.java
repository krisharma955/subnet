package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "actorId", source = "actor.id")
    @Mapping(target = "actorName", source = "actor.name")
    @Mapping(target = "body", source = "description")
    @Mapping(target = "workspaceId", source = "workspace.id")
    @Mapping(target = "channelId", source = "channel.id")
    @Mapping(target = "isRead", expression = "java(notification.isRead())")
    NotificationResponse toNotificationResponse(Notification notification);

}
