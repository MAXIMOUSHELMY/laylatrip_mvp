package LaylaTrip.hotel.service;

import LaylaTrip.hotel.dto.HotelSearchRequest;
import LaylaTrip.hotel.dto.HotelSearchResponse;
import LaylaTrip.provider.hotel.HotelProvider;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class HotelSearchService {

    private final HotelProvider hotelProvider;
    private final HotelPersistenceService persistenceService;

    public HotelSearchService(
            HotelProvider hotelProvider,
            HotelPersistenceService persistenceService) {

        this.hotelProvider = hotelProvider;
        this.persistenceService = persistenceService;
    }

    public List<HotelSearchResponse> search(
            HotelSearchRequest request,
            Long userId) {

        var offers = hotelProvider.search(request);

        persistenceService.saveOffers(
                hotelProvider.getProviderName(),
                offers,
                userId, request.occupancies()
        );

        return offers.stream()
                .sorted(Comparator.comparing(
                        HotelSearchResponse::totalPrice))
                .toList();
    }
}