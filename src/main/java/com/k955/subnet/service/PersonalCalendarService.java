package com.k955.subnet.service;

import com.k955.subnet.dtos.PersonalCalendar.PersonalEventRequest;
import com.k955.subnet.dtos.PersonalCalendar.PersonalEventResponse;
import com.k955.subnet.dtos.PersonalCalendar.UpdatePersonalEventRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PersonalCalendarService {

    PersonalEventResponse createEvent(@Valid PersonalEventRequest personalEventRequest);

    Page<PersonalEventResponse> getPersonalEvents(Pageable pageable);

    PersonalEventResponse getPersonalEventById(UUID eventId);

    PersonalEventResponse updatePersonalEventById(UUID eventId, @Valid UpdatePersonalEventRequest updatePersonalEventRequest);

    void deletePersonalEventById(UUID eventId);

}
