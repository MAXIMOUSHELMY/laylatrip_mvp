package LaylaTrip.booking.entity;

import LaylaTrip.hotel.entity.HotelOffer;
import jakarta.persistence.*;

@Entity
@Table(name = "hotel_bookings")
public class HotelBooking {

    @Id
    @Column(name = "booking_id")
    private Long bookingId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_offer_id", nullable = false)
    private HotelOffer hotelOffer;

    @Column(name = "provider_booking_reference")
    private String providerBookingReference;

    @Column(name = "confirmation_number", length = 100)
    private String confirmationNumber;

    public HotelBooking() {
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

    public HotelOffer getHotelOffer() {
        return hotelOffer;
    }

    public void setHotelOffer(HotelOffer hotelOffer) {
        this.hotelOffer = hotelOffer;
    }

    public String getProviderBookingReference() {
        return providerBookingReference;
    }

    public void setProviderBookingReference(String reference) {
        this.providerBookingReference = reference;
    }

    public String getConfirmationNumber() {
        return confirmationNumber;
    }

    public void setConfirmationNumber(String confirmationNumber) {
        this.confirmationNumber = confirmationNumber;
    }
}