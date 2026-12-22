package com.k955.subnet.service;

import com.k955.subnet.entity.Meeting;

import java.util.UUID;

public interface MeetingReminderService {

    void scheduleForMeeting(Meeting meeting);

    void cancelForMeeting(UUID meetingId);

    void processDueReminders();
}
