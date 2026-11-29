package com.laylatrip.booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface BookingRepository extends JpaRepository<Booking,UUID>{
 List<Booking> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
 Optional<Booking> findByUserIdAndIdempotencyKey(UUID userId,String idempotencyKey);
}
