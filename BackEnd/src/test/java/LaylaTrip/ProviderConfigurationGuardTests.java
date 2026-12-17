package LaylaTrip;

import LaylaTrip.provider.flight.DuffelFlightProvider;
import LaylaTrip.provider.hotel.LiteApiHotelProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Free/sandbox provider keys must fail closed with a clear 503 instead of
 * an NPE or fabricated results when they are missing or not sandbox keys.
 */
class ProviderConfigurationGuardTests {

    @Test
    void duffelWithoutSandboxTokenFailsClosed() {
        var provider = new DuffelFlightProvider(
                "https://api.duffel.com", null, null);
        var ex = assertThrows(ResponseStatusException.class,
                () -> provider.search(null));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
    }

    @Test
    void liteApiWithoutSandboxKeyFailsClosed() {
        var provider = new LiteApiHotelProvider(
                "https://api.liteapi.travel", null);
        var ex = assertThrows(ResponseStatusException.class,
                () -> provider.search(null));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
    }
}
