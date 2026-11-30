package LaylaTrip.flight.controller;

import LaylaTrip.flight.service.FlightRevalidationService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/flights/offers")
public class FlightRevalidationController {

    private final FlightRevalidationService service;

    public FlightRevalidationController(
            FlightRevalidationService service) {

        this.service = service;
    }

    @PostMapping("/{reference}/revalidate")
    public Map<String, Object> revalidate(
            @PathVariable("reference") String reference,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());

        return service.revalidate(reference, userId);
    }
}