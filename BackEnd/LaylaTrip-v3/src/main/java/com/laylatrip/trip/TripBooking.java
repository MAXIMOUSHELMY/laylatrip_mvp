package com.laylatrip.trip;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** A DEMO flight+hotel itinerary, NOT an external supplier reservation. */
@Entity
@Table(name = "demo_trip_bookings", uniqueConstraints =
        @UniqueConstraint(name = "uk_demo_trip_user_key", columnNames = {"user_id", "idempotency_key"}))
public class TripBooking {
    @Id private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "idempotency_key", nullable = false, length = 100) private String idempotencyKey;
    @Column(name = "flight_offer_id", nullable = false) private String flightOfferId;
    @Column(name = "hotel_offer_id", nullable = false) private String hotelOfferId;
    @Column(nullable = false) private int nights;
    @Column(nullable = false) private int travelers;
    @Column(name = "flight_total", nullable = false, precision = 18, scale = 2) private BigDecimal flightTotal;
    @Column(name = "hotel_total", nullable = false, precision = 18, scale = 2) private BigDecimal hotelTotal;
    @Column(name = "total_amount", nullable = false, precision = 18, scale = 2) private BigDecimal totalAmount;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Version private long version;

    protected TripBooking() { }

    public TripBooking(UUID userId, String key, TripQuoteService.TripQuote quote) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.idempotencyKey = key;
        this.flightOfferId = quote.flight().id();
        this.hotelOfferId = quote.hotel().id();
        this.nights = quote.nights();
        this.travelers = quote.travelers();
        this.flightTotal = quote.flightTotalEgp();
        this.hotelTotal = quote.hotelTotalEgp();
        this.totalAmount = quote.totalEgp();
        this.currency = "EGP";
        this.status = "PENDING_DEMO_PAYMENT";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getFlightOfferId() { return flightOfferId; }
    public String getHotelOfferId() { return hotelOfferId; }
    public int getNights() { return nights; }
    public int getTravelers() { return travelers; }
    public BigDecimal getFlightTotal() { return flightTotal; }
    public BigDecimal getHotelTotal() { return hotelTotal; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void demoPay() {
        if ("DEMO_PAID".equals(status)) return; // safe retry; no charge made
        if (!"PENDING_DEMO_PAYMENT".equals(status)) throw new IllegalStateException("Trip is not awaiting demo payment");
        status = "DEMO_PAID";
    }
    public void cancel() {
        if ("DEMO_PAID".equals(status)) throw new IllegalStateException("Paid demo trips need a separate refund flow");
        if (!"PENDING_DEMO_PAYMENT".equals(status)) throw new IllegalStateException("Trip is not pending");
        status = "CANCELLED";
    }
}
