package LaylaTrip.provider.hotel;

import LaylaTrip.hotel.dto.HotelSearchRequest;
import LaylaTrip.hotel.dto.HotelSearchResponse;

import java.util.List;

public interface HotelProvider {

    String getProviderName();

    List<HotelSearchResponse> search(
            HotelSearchRequest request
    );
}