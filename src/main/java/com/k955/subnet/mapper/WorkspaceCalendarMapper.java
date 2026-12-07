package com.k955.subnet.mapper;

import com.k955.subnet.dtos.WorkspaceCalendar.WorkspaceEventResponse;
import com.k955.subnet.entity.CalendarEvent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkspaceCalendarMapper {

    WorkspaceEventResponse toWorkspaceEventResponse(CalendarEvent calendarEvent);

}
