package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.PersonalCalendar.PersonalEventRequest;
import com.k955.subnet.dtos.PersonalCalendar.PersonalEventResponse;
import com.k955.subnet.dtos.PersonalCalendar.UpdatePersonalEventRequest;
import com.k955.subnet.entity.CalendarEvent;
import com.k955.subnet.entity.User;
import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.PersonalCalendarMapper;
import com.k955.subnet.repository.CalendarEventRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.PersonalCalendarService;
import com.k955.subnet.specification.PersonalCalendarSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PersonalCalendarServiceImpl implements PersonalCalendarService {

    private final CalendarEventRepository calendarEventRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final PersonalCalendarMapper personalCalendarMapper;

    @Override
    @Transactional
    public PersonalEventResponse createEvent(PersonalEventRequest personalEventRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Again!"
                ));

        validateEventTime(personalEventRequest.startAt(), personalEventRequest.endAt());

        CalendarEvent calendarEvent = CalendarEvent.builder()
                .title(personalEventRequest.title())
                .description(personalEventRequest.description())
                .scope(Scope.PERSONAL)
                .type(personalEventRequest.type())
                .createdBy(user)
                .personalOwner(user)
                .startAt(personalEventRequest.startAt())
                .endAt(personalEventRequest.endAt())
                .allDay(personalEventRequest.allDay())
                .build();
        CalendarEvent saved = calendarEventRepository.save(calendarEvent);

        return personalCalendarMapper.toPersonalEventResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PersonalEventResponse> getPersonalEvents(Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return calendarEventRepository
                .findAll(PersonalCalendarSpecification.filterBy(userId), pageable)
                .map(personalCalendarMapper::toPersonalEventResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PersonalEventResponse getPersonalEventById(UUID eventId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.PERSONAL || !calendarEvent.getPersonalOwner().getId().equals(userId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        return personalCalendarMapper.toPersonalEventResponse(calendarEvent);
    }

    @Override
    @Transactional
    public PersonalEventResponse updatePersonalEventById(UUID eventId, UpdatePersonalEventRequest updatePersonalEventRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.PERSONAL || !calendarEvent.getPersonalOwner().getId().equals(userId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        if(updatePersonalEventRequest.title() != null && !updatePersonalEventRequest.title().isBlank()) {
            calendarEvent.setTitle(updatePersonalEventRequest.title());
        }

        if (updatePersonalEventRequest.description() != null) {
            calendarEvent.setDescription(
                    updatePersonalEventRequest.description().isBlank() ? null : updatePersonalEventRequest.description()
            );
        }

        if(updatePersonalEventRequest.type() != null) {
            calendarEvent.setType(updatePersonalEventRequest.type());
        }

        if(updatePersonalEventRequest.status() != null) {
            calendarEvent.setStatus(updatePersonalEventRequest.status());
        }

        if(updatePersonalEventRequest.startAt() != null) {
            calendarEvent.setStartAt(updatePersonalEventRequest.startAt());
        }

        if(updatePersonalEventRequest.endAt() != null) {
            calendarEvent.setEndAt(updatePersonalEventRequest.endAt());
        }

        if(updatePersonalEventRequest.allDay() != null) {
            calendarEvent.setAllDay(updatePersonalEventRequest.allDay());
        }

        CalendarEvent saved = calendarEventRepository.save(calendarEvent);

        validateEventTime(saved.getStartAt(), saved.getEndAt());

        return personalCalendarMapper.toPersonalEventResponse(saved);
    }

    @Override
    @Transactional
    public void deletePersonalEventById(UUID eventId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.PERSONAL || !calendarEvent.getPersonalOwner().getId().equals(userId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        calendarEventRepository.delete(calendarEvent);
    }

    /// Util Methods

    private void validateEventTime(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BadRequestException(
                    ErrorCode.INVALID_EVENT_TIME_RANGE, "Event end time must be after start time."
            );
        }
    }

}
