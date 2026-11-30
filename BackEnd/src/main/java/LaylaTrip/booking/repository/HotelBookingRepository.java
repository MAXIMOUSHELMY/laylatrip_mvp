package LaylaTrip.booking.repository;

import LaylaTrip.booking.entity.HotelBooking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HotelBookingRepository
        extends JpaRepository<HotelBooking, Long> {
}