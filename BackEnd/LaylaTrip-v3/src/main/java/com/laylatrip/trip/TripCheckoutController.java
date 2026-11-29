package com.laylatrip.trip;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/** These routes are intentionally absent in non-demo deployments. */
@org.springframework.context.annotation.Profile("!production")
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
@RestController
@RequestMapping("/api/v1/trips")
public class TripCheckoutController {
    private final TripCheckoutService service;
    public TripCheckoutController(TripCheckoutService service) { this.service = service; }
    public record PreviewRequest(@NotBlank String flightOfferId, @NotBlank String hotelOfferId,
            @Min(1) @Max(60) int nights, @Min(1) @Max(9) int travelers) { }
    public record CreateRequest(@NotBlank String flightOfferId, @NotBlank String hotelOfferId,
            @Min(1) @Max(60) int nights, @Min(1) @Max(9) int travelers,
            @NotNull @DecimalMin("0.01") BigDecimal expectedTotalEgp,
            boolean acknowledgeDemo) { }
    private UUID user(JwtAuthenticationToken token) { return UUID.fromString(token.getToken().getSubject()); }
    @PostMapping("/preview")
    public TripQuoteService.TripQuote preview(@Valid @RequestBody PreviewRequest req) {
        return service.preview(req.flightOfferId(), req.hotelOfferId(), req.nights(), req.travelers());
    }
    @PostMapping
    public TripBooking create(@Valid @RequestBody CreateRequest req,
            @RequestHeader("Idempotency-Key") String key, JwtAuthenticationToken token) {
        return service.create(user(token), key, req.flightOfferId(), req.hotelOfferId(),
                req.nights(), req.travelers(), req.expectedTotalEgp(), req.acknowledgeDemo());
    }
    @GetMapping public List<TripBooking> mine(JwtAuthenticationToken token) { return service.mine(user(token)); }
    @PostMapping("/{id}/demo-confirm")
    public Map<String, Object> demoConfirm(@PathVariable UUID id, JwtAuthenticationToken token) {
        return Map.of("mode", "DEMO", "trip", service.demoPay(user(token), id),
                "notice", "No money was taken and no supplier reservation or ticket was issued.");
    }
    @PostMapping("/{id}/cancel")
    public TripBooking cancel(@PathVariable UUID id, JwtAuthenticationToken token) { return service.cancel(user(token), id); }
}
