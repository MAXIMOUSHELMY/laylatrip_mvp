package LaylaTrip.booking.entity;

import LaylaTrip.flight.entity.FlightOffer;
import jakarta.persistence.*;

@Entity
@Table(name = "flight_bookings")
public class FlightBooking {

    @Id
    @Column(name = "booking_id")
    private Long bookingId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_offer_id", nullable = false)
    private FlightOffer flightOffer;

    @Column(name = "provider_booking_reference")
    private String providerBookingReference;

    @Column(name = "ticket_number", length = 100)
    private String ticketNumber;

    public FlightBooking() {
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public FlightOffer getFlightOffer() {
        return flightOffer;
    }

    public void setFlightOffer(FlightOffer flightOffer) {
        this.flightOffer = flightOffer;
    }

    public String getProviderBookingReference() {
        return providerBookingReference;
    }

    public void setProviderBookingReference(String reference) {
        this.providerBookingReference = reference;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }
}