package com.laylatrip.traveler;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Authenticated saved travelers CRUD controller matching /api/v1/travelers.
 */
@RestController
@RequestMapping("/api/v1/travelers")
public class TravelerController {

    public record TravelerRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            String nationality,
            String passportNumber,
            String dateOfBirth,
            String gender
    ) {}

    public record TravelerDto(
            String id,
            String firstName,
            String lastName,
            String nationality,
            String passportNumber,
            String dateOfBirth,
            String gender
    ) {}

    private final Map<UUID, List<TravelerDto>> store = new ConcurrentHashMap<>();

    @GetMapping
    public List<TravelerDto> list(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return List.copyOf(store.getOrDefault(userId, List.of()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TravelerDto create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TravelerRequest req) {
        UUID userId = UUID.fromString(jwt.getSubject());
        TravelerDto dto = new TravelerDto(
                UUID.randomUUID().toString(),
                req.firstName().trim(),
                req.lastName().trim(),
                req.nationality(),
                req.passportNumber(),
                req.dateOfBirth(),
                req.gender()
        );
        store.compute(userId, (k, v) -> {
            List<TravelerDto> list = v == null ? new ArrayList<>() : new ArrayList<>(v);
            list.add(dto);
            return list;
        });
        return dto;
    }

    @PutMapping("/{travelerId}")
    public TravelerDto update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String travelerId,
            @Valid @RequestBody TravelerRequest req) {
        UUID userId = UUID.fromString(jwt.getSubject());
        List<TravelerDto> list = store.getOrDefault(userId, List.of());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(travelerId)) {
                TravelerDto updated = new TravelerDto(
                        travelerId,
                        req.firstName().trim(),
                        req.lastName().trim(),
                        req.nationality(),
                        req.passportNumber(),
                        req.dateOfBirth(),
                        req.gender()
                );
                list.set(i, updated);
                return updated;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Traveler not found");
    }

    @DeleteMapping("/{travelerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String travelerId) {
        UUID userId = UUID.fromString(jwt.getSubject());
        List<TravelerDto> list = store.get(userId);
        if (list == null || !list.removeIf(t -> t.id().equals(travelerId))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Traveler not found");
        }
    }
}
