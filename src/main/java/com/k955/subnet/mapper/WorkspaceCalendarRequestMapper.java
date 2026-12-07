package com.k955.subnet.mapper;

import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitResponse;
import com.k955.subnet.entity.CalendarEventRequest;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkspaceCalendarRequestMapper {

    EventSubmitResponse toEventSubmitResponse(CalendarEventRequest calendarEventRequest);

}
