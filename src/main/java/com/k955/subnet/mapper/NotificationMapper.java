package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationResponse toNotificationResponse(Notification notification);

}
