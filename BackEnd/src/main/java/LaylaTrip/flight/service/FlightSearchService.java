package LaylaTrip.flight.service;

import LaylaTrip.flight.dto.FlightSearchRequest;
import LaylaTrip.flight.dto.FlightSearchResponse;
import LaylaTrip.provider.flight.FlightProvider;
import LaylaTrip.provider.ProviderMoney;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class FlightSearchService {

    private final FlightProvider flightProvider;
    private final FlightPersistenceService persistenceService;

    public FlightSearchService(
            FlightProvider flightProvider,
            FlightPersistenceService persistenceService) {

        this.flightProvider = flightProvider;
        this.persistenceService = persistenceService;
    }

    public List<FlightSearchResponse> search(
            FlightSearchRequest request,
            Long userId) {

        var providerOffers = flightProvider.search(request);
        Instant fetchedAt = Instant.now();
        var offers = providerOffers
                .stream()
                .filter(offer -> offer.expiresAt() != null
                        && offer.expiresAt().isAfter(fetchedAt))
                .filter(offer -> ProviderMoney.fitsOfferStorage(offer.totalPrice(), offer.currency()))
                .toList();

        persistenceService.saveOffers(
                flightProvider.getProviderName(),
                offers, userId, fetchedAt
        );

        return offers.stream()
                .sorted(
                        Comparator.comparing(
                                FlightSearchResponse::currency)
                                .thenComparing(
                                        FlightSearchResponse::totalPrice)
                )
                .toList();
    }
}
