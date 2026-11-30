package LaylaTrip.flight.controller;

import LaylaTrip.flight.dto.FlightSearchRequest;
import LaylaTrip.flight.dto.FlightSearchResponse;
import LaylaTrip.flight.service.FlightSearchService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/flights")
public class FlightSearchController {

    private final FlightSearchService service;

    public FlightSearchController(FlightSearchService service) {
        this.service = service;
    }

    @PostMapping("/search")
    public List<FlightSearchResponse> search(
            @Valid @RequestBody FlightSearchRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());

        return service.search(request, userId);
    }
}