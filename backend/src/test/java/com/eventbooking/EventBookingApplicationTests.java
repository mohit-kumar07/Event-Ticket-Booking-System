package com.eventbooking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EventBookingApplicationTests {

    @Autowired
    private Clock clock;

    @Test
    void contextLoadsAndClockBeanIsAvailable() {
        assertThat(clock).isNotNull();
    }
}
