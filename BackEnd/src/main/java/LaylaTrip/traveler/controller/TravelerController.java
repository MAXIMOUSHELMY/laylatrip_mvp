package LaylaTrip.traveler.controller;

import LaylaTrip.traveler.dto.TravelerRequest;
import LaylaTrip.traveler.dto.TravelerResponse;
import LaylaTrip.traveler.service.TravelerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/travelers")
public class TravelerController {

    private final TravelerService service;

    public TravelerController(TravelerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TravelerResponse create(
            @Valid @RequestBody TravelerRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return service.create(
                Long.valueOf(jwt.getSubject()),
                request
        );
    }

    @GetMapping
    public List<TravelerResponse> findAll(
            @AuthenticationPrincipal Jwt jwt) {

        return service.findAll(
                Long.valueOf(jwt.getSubject())
        );
    }

    @GetMapping("/{id}")
    public TravelerResponse findById(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal Jwt jwt) {

        return service.findById(
                id,
                Long.valueOf(jwt.getSubject())
        );
    }

    @PutMapping("/{id}")
    public TravelerResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody TravelerRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return service.update(
                id,
                Long.valueOf(jwt.getSubject()),
                request
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal Jwt jwt) {

        service.delete(
                id,
                Long.valueOf(jwt.getSubject())
        );
    }
}