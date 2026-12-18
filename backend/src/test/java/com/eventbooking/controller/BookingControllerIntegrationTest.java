package com.eventbooking.controller;

import com.eventbooking.entity.Booking;
import com.eventbooking.entity.BookingStatus;
import com.eventbooking.entity.Event;
import com.eventbooking.entity.EventCategory;
import com.eventbooking.entity.User;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> !u.getEmail().equalsIgnoreCase("admin@test.com"))
                .forEach(userRepository::delete);

        adminToken = login("admin@test.com", "AdminPassword123!");
        userToken = registerAndGetToken("Alice", "alice@example.com", "password123");
    }

    @Test
    void bookTicketsCreatesBookingSnapshotsPriceAndDecreasesSeats() throws Exception {
        Event event = eventRepository.save(new Event(
                "BOOK-1", "Rock Show", "Dome", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(5), new BigDecimal("45.00"), 10));

        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("BOOK-1"))
                .andExpect(jsonPath("$.tickets").value(3))
                .andExpect(jsonPath("$.totalPrice").value(135.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        Event refreshed = eventRepository.findById(event.getId()).orElseThrow();
        assertThat(refreshed.getSeatsAvailable()).isEqualTo(7);

        // Even if admin updates price later, booking snapshot keeps 135.00
        String updateBody = objectMapper.writeValueAsString(Map.of(
                "code", "BOOK-1",
                "name", "Rock Show",
                "venue", "Dome",
                "category", "concert",
                "dateTime", event.getDateTime().toString(),
                "price", new BigDecimal("90.00"),
                "seatsAvailable", 7
        ));
        mockMvc.perform(put("/api/events/" + event.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());

        assertThat(bookingRepository.findAll().get(0).getTotalPrice()).isEqualByComparingTo("135.00");
    }

    @Test
    void bookTicketsRejectsInvalidCountsOversellingAndPastEventsWithoutChangingSeats() throws Exception {
        Event upcoming = eventRepository.save(new Event(
                "BOOK-2", "Limited Show", "Club", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(3), new BigDecimal("20.00"), 2));
        Event past = eventRepository.save(new Event(
                "PAST-2", "Old Show", "Club", EventCategory.THEATRE,
                LocalDateTime.now().minusHours(2), new BigDecimal("20.00"), 10));

        // 0 tickets -> 400
        mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 0}"))
                .andExpect(status().isBadRequest());

        // Fractional tickets -> 400
        mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1.5}"))
                .andExpect(status().isBadRequest());

        // More than available -> 409
        mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 5}"))
                .andExpect(status().isConflict());

        assertThat(eventRepository.findById(upcoming.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(2);

        // Past event -> 409
        mockMvc.perform(post("/api/events/" + past.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1}"))
                .andExpect(status().isConflict());

        assertThat(eventRepository.findById(past.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void bookTicketsEnforcesMaximumFiveTicketsPerBooking() throws Exception {
        Event event = eventRepository.save(new Event(
                "MAX-5", "Arena Show", "Main Arena", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(5), new BigDecimal("30.00"), 20));

        // 6 tickets -> 400 and seats stay 20
        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(20);

        // 5 tickets -> 201 and seats drop to 15
        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tickets").value(5));

        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(15);
    }

    @Test
    void getMyBookingsReturnsOnlyCurrentUsersBookings() throws Exception {
        String otherUserToken = registerAndGetToken("Bob", "bob@example.com", "password123");
        Event event = eventRepository.save(new Event(
                "ME-1", "Comedy Night", "Laugh Club", EventCategory.THEATRE,
                LocalDateTime.now().plusDays(4), new BigDecimal("35.00"), 30));

        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + otherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].eventCode").value("ME-1"))
                .andExpect(jsonPath("$[0].tickets").value(2));

        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cancelBookingEnforcesOwnerBeforeStartAndIdempotency() throws Exception {
        String otherUserToken = registerAndGetToken("Bob", "bob@example.com", "password123");
        Event futureEvent = eventRepository.save(new Event(
                "CAN-1", "Opera Night", "Royal Theatre", EventCategory.THEATRE,
                LocalDateTime.now().plusDays(5), new BigDecimal("100.00"), 10));

        MvcResult bookResult = mockMvc.perform(post("/api/events/" + futureEvent.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 4}"))
                .andExpect(status().isCreated())
                .andReturn();

        long bookingId = objectMapper.readTree(bookResult.getResponse().getContentAsString()).get("id").asLong();
        assertThat(eventRepository.findById(futureEvent.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(6);

        // Non-owner gets 403
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isForbidden());

        // Owner cancels -> 200, status CANCELLED, seats restored to 10
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(eventRepository.findById(futureEvent.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);

        // Second cancel -> 409, seats stay 10
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isConflict());

        assertThat(eventRepository.findById(futureEvent.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);

        // Booking for already started event cannot be cancelled -> 409
        Event startedEvent = eventRepository.save(new Event(
                "CAN-PAST", "Started Match", "Arena", EventCategory.SPORTS,
                LocalDateTime.now().minusMinutes(10), new BigDecimal("50.00"), 20));
        User alice = userRepository.findByEmailIgnoreCase("alice@example.com").orElseThrow();
        Booking startedBooking = bookingRepository.save(new Booking(
                alice, startedEvent, 2, new BigDecimal("100.00"),
                LocalDateTime.now().minusDays(1), BookingStatus.CONFIRMED));

        mockMvc.perform(post("/api/bookings/" + startedBooking.getId() + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isConflict());

        // Missing booking -> 404
        mockMvc.perform(post("/api/bookings/99999/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("name", name, "email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
