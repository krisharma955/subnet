package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Meeting.MeetingParticipantResponse;
import com.k955.subnet.dtos.Meeting.MeetingResponse;
import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.entity.Meeting;
import com.k955.subnet.entity.MeetingParticipant;
import com.k955.subnet.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MeetingMapper {

    @Mapping(source = "workspace.id", target = "workspaceId")
    @Mapping(source = "calendarEvent.id", target = "calendarEventId")
    @Mapping(source = "host.id", target = "hostId")
    MeetingResponse toMeetingResponse(Meeting meeting);

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.name", target = "name")
    @Mapping(source = "user.email", target = "email")
    MeetingParticipantResponse toParticipantResponse(MeetingParticipant participant);

    UserProfileResponse toUserProfileResponse(User user);
}
