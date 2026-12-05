package com.k955.subnet.controller;

import com.k955.subnet.dtos.PersonalCalendar.PersonalEventRequest;
import com.k955.subnet.dtos.PersonalCalendar.PersonalEventResponse;
import com.k955.subnet.dtos.PersonalCalendar.UpdatePersonalEventRequest;
import com.k955.subnet.service.PersonalCalendarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/calendar/personal/events")
@RequiredArgsConstructor
public class PersonalCalendarController {

    private final PersonalCalendarService personalCalendarService;

    @PostMapping
    public ResponseEntity<PersonalEventResponse> createPersonalEvent(@Valid @RequestBody PersonalEventRequest personalEventRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(personalCalendarService.createEvent(personalEventRequest));
    }

    @GetMapping
    public ResponseEntity<Page<PersonalEventResponse>> getPersonalEvents(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(personalCalendarService.getPersonalEvents(pageable));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<PersonalEventResponse> getPersonalEventById(@PathVariable UUID eventId) {
        return ResponseEntity.ok(personalCalendarService.getPersonalEventById(eventId));
    }

    @PatchMapping("/{eventId}")
    public ResponseEntity<PersonalEventResponse> updatePersonalEventById(
            @PathVariable UUID eventId,
            @Valid @RequestBody UpdatePersonalEventRequest updatePersonalEventRequest
    ) {
        return ResponseEntity.ok(personalCalendarService.updatePersonalEventById(eventId, updatePersonalEventRequest));
    }

    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> deletePersonalEventById(@PathVariable UUID eventId) {
        personalCalendarService.deletePersonalEventById(eventId);
        return ResponseEntity.noContent().build();
    }

}
