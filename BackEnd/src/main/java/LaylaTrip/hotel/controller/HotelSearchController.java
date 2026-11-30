package LaylaTrip.hotel.controller;

import LaylaTrip.hotel.dto.HotelSearchRequest;
import LaylaTrip.hotel.dto.HotelSearchResponse;
import LaylaTrip.hotel.service.HotelSearchService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hotels")
public class HotelSearchController {

    private final HotelSearchService service;

    public HotelSearchController(HotelSearchService service) {
        this.service = service;
    }

    @PostMapping("/search")
    public List<HotelSearchResponse> search(
            @Valid @RequestBody HotelSearchRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());

        return service.search(request, userId);
    }
}