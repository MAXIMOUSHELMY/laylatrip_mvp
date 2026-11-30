package LaylaTrip.booking.repository;

import LaylaTrip.booking.entity.ProviderBookingAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProviderBookingAttemptRepository
        extends JpaRepository<ProviderBookingAttempt, Long> {

    List<ProviderBookingAttempt> findByBooking_Id(Long bookingId);

    Optional<ProviderBookingAttempt> findByIdempotencyKey(
            String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);
}