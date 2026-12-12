package com.eventbooking.repository;

import com.eventbooking.entity.Booking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"event", "user"})
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"event", "user"})
    Optional<Booking> findWithDetailsById(Long id);

    boolean existsByEventId(Long eventId);
}
