package com.eventbooking.service;

import com.eventbooking.dto.EventRequest;
import com.eventbooking.dto.EventResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application service managing event catalog operations.
 */
@Service
public class EventService {

    public EventResponse createEvent(EventRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<EventResponse> listUpcomingEvents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public EventResponse updateEvent(Long id, EventRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteEvent(Long id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
