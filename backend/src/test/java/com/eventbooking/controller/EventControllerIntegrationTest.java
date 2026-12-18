package com.eventbooking.controller;

import com.eventbooking.entity.Event;
import com.eventbooking.entity.EventCategory;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventControllerIntegrationTest {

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
        userToken = registerAndGetToken("Regular User", "user@example.com", "password123");
    }

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void normalUserCannotCreateUpdateOrDeleteEvents() throws Exception {
        String payload = eventPayload("EVT-1", "Concert", "Stadium", "concert",
                LocalDateTime.now().plusDays(5), "99.00", 100);

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        Event saved = eventRepository.save(new Event(
                "EVT-EXIST", "Existing", "Hall", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(2), new BigDecimal("50.00"), 30));

        mockMvc.perform(put("/api/events/" + saved.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/" + saved.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateUpdateAndDeleteEventAndDuplicateCodeIsRejected() throws Exception {
        String payload = eventPayload("LIVE-01", "Jazz Night", "Blue Note", "concert",
                LocalDateTime.now().plusDays(10), "75.00", 150);

        MvcResult createResult = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("LIVE-01"))
                .andExpect(jsonPath("$.category").value("concert"))
                .andReturn();

        long eventId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate code rejected with 409
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Create second event to test duplicate code on update
        String secondPayload = eventPayload("LIVE-02", "Tech Conf", "Center", "conference",
                LocalDateTime.now().plusDays(12), "120.00", 200);
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondPayload))
                .andExpect(status().isCreated());

        // Updating event 1 with event 2's code fails with 409
        String conflictingUpdate = eventPayload("LIVE-02", "Jazz Updated", "Blue Note", "concert",
                LocalDateTime.now().plusDays(11), "85.00", 160);
        mockMvc.perform(put("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictingUpdate))
                .andExpect(status().isConflict());

        // Updating event 1 with its own code succeeds
        String validUpdate = eventPayload("LIVE-01", "Jazz Updated", "Main Hall", "concert",
                LocalDateTime.now().plusDays(11), "85.00", 160);
        mockMvc.perform(put("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jazz Updated"))
                .andExpect(jsonPath("$.venue").value("Main Hall"));

        // Delete event
        mockMvc.perform(delete("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Deleting again returns 404
        mockMvc.perform(delete("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void listUpcomingEventsExcludesPastEvents() throws Exception {
        eventRepository.save(new Event(
                "PAST-01", "Past Show", "Old Hall", EventCategory.THEATRE,
                LocalDateTime.now().minusDays(2), new BigDecimal("25.00"), 40));
        eventRepository.save(new Event(
                "FUT-01", "Future Match", "National Stadium", EventCategory.SPORTS,
                LocalDateTime.now().plusDays(3), new BigDecimal("60.00"), 500));

        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("FUT-01"));
    }

    @Test
    void searchEventsFiltersByNameVenueCategoryDateRangeAndPriceRange() throws Exception {
        LocalDateTime day1 = LocalDateTime.now().plusDays(5).withHour(18).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime day2 = LocalDateTime.now().plusDays(10).withHour(19).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime day3 = LocalDateTime.now().plusDays(20).withHour(20).withMinute(0).withSecond(0).withNano(0);

        eventRepository.save(new Event("SRCH-1", "Symphony Live", "Grand Hall", EventCategory.CONCERT, day1, new BigDecimal("50.00"), 100));
        eventRepository.save(new Event("SRCH-2", "Java Conf", "Tech Center", EventCategory.CONFERENCE, day2, new BigDecimal("150.00"), 200));
        eventRepository.save(new Event("SRCH-3", "Derby Match", "Grand Stadium", EventCategory.SPORTS, day3, new BigDecimal("80.00"), 300));

        // Filter by name and venue
        mockMvc.perform(get("/api/events/search")
                        .header("Authorization", "Bearer " + userToken)
                        .param("name", "symphony")
                        .param("venue", "grand"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("SRCH-1"));

        // Filter by category and price range
        mockMvc.perform(get("/api/events/search")
                        .header("Authorization", "Bearer " + userToken)
                        .param("category", "conference")
                        .param("minPrice", "100")
                        .param("maxPrice", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("SRCH-2"));

        // Filter by date range (date-only strings)
        mockMvc.perform(get("/api/events/search")
                        .header("Authorization", "Bearer " + userToken)
                        .param("dateFrom", day2.toLocalDate().toString())
                        .param("dateTo", day3.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("SRCH-2"))
                .andExpect(jsonPath("$[1].code").value("SRCH-3"));

        // Invalid category returns 400
        mockMvc.perform(get("/api/events/search")
                        .header("Authorization", "Bearer " + userToken)
                        .param("category", "invalid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addSeatsRequiresAdminAndWholePositiveInteger() throws Exception {
        Event saved = eventRepository.save(new Event(
                "SEATS-1", "Seat Show", "Arena", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(4), new BigDecimal("55.00"), 20));

        // Normal user gets 403
        mockMvc.perform(post("/api/events/" + saved.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 10}"))
                .andExpect(status().isForbidden());

        // Zero, fractional, or > 5 seats rejected with 400
        mockMvc.perform(post("/api/events/" + saved.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/events/" + saved.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 2.5}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/events/" + saved.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 6}"))
                .andExpect(status().isBadRequest());

        // Admin adds 5 seats -> 25
        mockMvc.perform(post("/api/events/" + saved.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(25));

        // Missing event returns 404
        mockMvc.perform(post("/api/events/99999/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 5}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteEventWithExistingBookingsReturns409() throws Exception {
        Event saved = eventRepository.save(new Event(
                "DEL-BOOKED", "Booked Show", "Arena", EventCategory.CONCERT,
                LocalDateTime.now().plusDays(4), new BigDecimal("40.00"), 20));

        mockMvc.perform(post("/api/events/" + saved.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/events/" + saved.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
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

    private String eventPayload(
            String code, String name, String venue, String category,
            LocalDateTime dateTime, String price, int seatsAvailable) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "code", code,
                "name", name,
                "venue", venue,
                "category", category,
                "dateTime", dateTime.toString(),
                "price", new BigDecimal(price),
                "seatsAvailable", seatsAvailable
        ));
    }
}
