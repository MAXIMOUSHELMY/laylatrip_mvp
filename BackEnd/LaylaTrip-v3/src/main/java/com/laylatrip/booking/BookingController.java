package com.laylatrip.booking;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@org.springframework.context.annotation.Profile("!production")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.demo.enabled", havingValue="true")
@RestController @RequestMapping("/api/v1/bookings")
public class BookingController {
 private final BookingService bookings;
 public BookingController(BookingService bookings){this.bookings=bookings;}
 public record CreateBookingRequest(@NotBlank String offerId){}
 private UUID user(JwtAuthenticationToken token){return UUID.fromString(token.getToken().getSubject());}
 @PostMapping public Booking create(@RequestBody @Valid CreateBookingRequest req,@RequestHeader("Idempotency-Key") String key,JwtAuthenticationToken token){return bookings.create(user(token),req.offerId(),key);}
 @GetMapping public List<Booking> mine(JwtAuthenticationToken token){return bookings.mine(user(token));}
 @PostMapping("/{id}/cancel") public Booking cancel(@PathVariable UUID id,JwtAuthenticationToken token){return bookings.cancel(user(token),id);}
}
