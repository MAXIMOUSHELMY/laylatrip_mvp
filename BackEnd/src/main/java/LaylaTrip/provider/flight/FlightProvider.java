package LaylaTrip.provider.flight;

import LaylaTrip.flight.dto.FlightSearchRequest;
import LaylaTrip.flight.dto.FlightSearchResponse;

import java.util.List;

public interface FlightProvider {

    String getProviderName();

    List<FlightSearchResponse> search(
            FlightSearchRequest request
    );
}