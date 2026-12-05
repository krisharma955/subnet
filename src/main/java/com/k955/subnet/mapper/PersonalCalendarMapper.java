package com.k955.subnet.mapper;

import com.k955.subnet.dtos.PersonalCalendar.PersonalEventResponse;
import com.k955.subnet.entity.CalendarEvent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PersonalCalendarMapper {

    PersonalEventResponse toPersonalEventResponse(CalendarEvent calendarEvent);

}
