package LaylaTrip.booking.checkout;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
final class BookingController {
    private final UnifiedBookingService service;

    BookingController(UnifiedBookingService service) { this.service = service; }

    @PostMapping("/flights/bookings")
    BookingResponse flight(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody BookingRequest request) {
        return service.book(user(jwt), SandboxBookingProvider.Kind.FLIGHT, key, request);
    }

    @PostMapping("/hotels/bookings")
    BookingResponse hotel(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody BookingRequest request) {
        return service.book(user(jwt), SandboxBookingProvider.Kind.HOTEL, key, request);
    }

    record PriceInput(@jakarta.validation.constraints.Size(max = 20000) String offerReference,
                      java.util.UUID prebookSessionId) {}

    @PostMapping("/flights/bookings/price")
    UnifiedBookingService.PriceApproval flightPrice(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PriceInput price) {
        return service.quote(user(jwt), SandboxBookingProvider.Kind.FLIGHT, price.offerReference(), price.prebookSessionId());
    }

    @PostMapping("/hotels/bookings/price")
    UnifiedBookingService.PriceApproval hotelPrice(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PriceInput price) {
        return service.quote(user(jwt), SandboxBookingProvider.Kind.HOTEL, price.offerReference(), price.prebookSessionId());
    }

    @GetMapping("/bookings")
    List<BookingResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "before", defaultValue = "9223372036854775807") long before) {
        return service.list(user(jwt), before);
    }

    @GetMapping("/bookings/{id}")
    BookingResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return service.detail(user(jwt), id);
    }

    @GetMapping("/bookings/{id}/history")
    List<CheckoutStore.Event> history(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return service.history(user(jwt), id);
    }

    @PostMapping("/bookings/{id}/reconcile")
    BookingResponse reconcile(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return service.reconcile(user(jwt), id);
    }

    @PostMapping("/bookings/{id}/cancellation-quote")
    UnifiedBookingService.CancellationQuote quote(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return service.cancellationQuote(user(jwt), id);
    }

    record Cancellation(String quote, Boolean acceptPossibleHotelCharges) {}

    @PostMapping("/bookings/{id}/cancel")
    BookingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id,
            @RequestBody Cancellation request) {
        return service.cancel(user(jwt), id, request.quote(), Boolean.TRUE.equals(request.acceptPossibleHotelCharges()));
    }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
