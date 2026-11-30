package LaylaTrip.flight.repository;

import LaylaTrip.flight.entity.FlightOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FlightOfferRepository
        extends JpaRepository<FlightOffer, Long> {

    List<FlightOffer> findByProviderId(Long providerId);

    List<FlightOffer> findByOriginAirportIdAndDestinationAirportId(
            Long originAirportId,
            Long destinationAirportId
    );
}