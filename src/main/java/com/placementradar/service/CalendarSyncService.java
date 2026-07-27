package com.placementradar.service;

import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.placementradar.model.EmailRecord;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.Date;

/**
 * Wraps the Google Calendar API client. The actual Calendar instance is built
 * per-user from their OAuth2 refresh token (obtained at login) -- see
 * GoogleApiClientFactory (not shown here) for how that credential is resolved.
 */
@Service
public class CalendarSyncService {

    public String createOaEvent(Calendar calendarClient, EmailRecord record) {
        if (record.getOaDateTime() == null) {
            throw new IllegalArgumentException("Record has no OA date/time to sync");
        }

        Event event = new Event()
                .setSummary("Online Assessment - " + record.getCompanyName())
                .setDescription("Auto-created by PlacementRadar from a placement email.");

        Date start = Date.from(record.getOaDateTime());
        Date end = Date.from(record.getOaDateTime().plusSeconds(3600)); // default 1h block

        event.setStart(new EventDateTime().setDateTime(new com.google.api.client.util.DateTime(start))
                .setTimeZone(ZoneId.systemDefault().getId()));
        event.setEnd(new EventDateTime().setDateTime(new com.google.api.client.util.DateTime(end))
                .setTimeZone(ZoneId.systemDefault().getId()));

        try {
            Event created = calendarClient.events().insert("primary", event).execute();
            record.getAuditLog().add(new EmailRecord.AuditEntry(
                    "CALENDAR_EVENT_CREATED", "OA event for " + record.getCompanyName() + " -> " + created.getId()));
            return created.getId();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create calendar event", e);
        }
    }

    /** Supports the undo feature: removes a previously auto-created event. */
    public void undoEvent(Calendar calendarClient, EmailRecord record) {
        if (record.getCalendarEventId() == null) return;
        try {
            calendarClient.events().delete("primary", record.getCalendarEventId()).execute();
            record.getAuditLog().add(new EmailRecord.AuditEntry(
                    "CALENDAR_EVENT_REMOVED", "Undo for event " + record.getCalendarEventId()));
            record.setCalendarEventId(null);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to undo calendar event", e);
        }
    }
}
