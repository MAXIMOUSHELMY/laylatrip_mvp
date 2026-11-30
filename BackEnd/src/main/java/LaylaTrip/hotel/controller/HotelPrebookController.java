package LaylaTrip.hotel.controller;

import LaylaTrip.hotel.dto.HotelPrebookRequest;
import LaylaTrip.hotel.service.HotelPrebookService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/hotels")
public class HotelPrebookController {

    private final HotelPrebookService service;

    public HotelPrebookController(
            HotelPrebookService service) {

        this.service = service;
    }

    @PostMapping("/prebook/reconcile")
    public Map<String, String> reconcile(@Valid @RequestBody HotelPrebookRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return Map.of("status", service.reconcile(request.offerReference(), Long.parseLong(jwt.getSubject())));
    }

    @PostMapping("/prebook")
    public Map<String, Object> prebook(
            @Valid @RequestBody HotelPrebookRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());

        return service.prebook(
                request.offerReference(),
                userId
        );
    }
}