package com.laylatrip.trip;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TripBookingRepository extends JpaRepository<TripBooking, UUID> {
    Optional<TripBooking> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
    List<TripBooking> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
}
