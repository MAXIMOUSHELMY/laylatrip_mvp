package com.laylatrip.payment;
import com.laylatrip.booking.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@org.springframework.context.annotation.Profile("!production")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.demo.enabled",havingValue="true")
@RestController @RequestMapping("/api/v1/payments")
public class PaymentController {
 private final BookingService bookings;
 public PaymentController(BookingService bookings){this.bookings=bookings;}
 @PostMapping("/{bookingId}/demo-confirm") public Map<String,Object> demoConfirm(@PathVariable UUID bookingId,JwtAuthenticationToken token){
  var booking=bookings.pay(UUID.fromString(token.getToken().getSubject()),bookingId);
  return Map.of("mode","DEMO","paymentStatus","SIMULATED_SUCCESS","booking",booking,
      "notice","No money was collected and no ticket or hotel reservation was issued.");
 }
}
