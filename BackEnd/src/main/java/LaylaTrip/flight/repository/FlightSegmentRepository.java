package LaylaTrip.flight.repository;

import LaylaTrip.flight.entity.FlightSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FlightSegmentRepository
        extends JpaRepository<FlightSegment, Long> {

    List<FlightSegment> findByFlightOfferIdOrderBySegmentOrderAsc(
            Long flightOfferId
    );
}