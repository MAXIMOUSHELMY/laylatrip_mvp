package LaylaTrip.booking.checkout;

import java.math.BigDecimal;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record BookingResponse(long id, String type, String status, BigDecimal amount, String currency,
        String paymentStatus, boolean simulatedPayment, String confirmationReference,
        JsonNode itinerary, Instant createdAt) {}
