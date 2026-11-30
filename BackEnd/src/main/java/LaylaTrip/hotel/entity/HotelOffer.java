package LaylaTrip.hotel.entity;

import LaylaTrip.provider.entity.TravelProvider;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Clock;

@Entity
@Table(name = "hotel_offers")
public class HotelOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private TravelProvider provider;

    @Column(name = "provider_offer_reference",
        nullable = false,
        columnDefinition = "TEXT")
private String providerOfferReference;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Column(name = "rooms_count", nullable = false)
    private Integer roomsCount;

    @Column(name = "guests_count", nullable = false)
    private Integer guestsCount;

    @Column(name = "room_description", length = 500)
    private String roomDescription;

    @Column(name = "total_price", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3,
            columnDefinition = "CHAR(3)")
    private String currency;

    @Column(name = "cancellation_policy",
            columnDefinition = "TEXT")
    private String cancellationPolicy;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "fetched_at")
    private LocalDateTime fetchedAt;

    public HotelOffer() {
    }

    public Long getId() {
        return id;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    public TravelProvider getProvider() {
        return provider;
    }

    public void setProvider(TravelProvider provider) {
        this.provider = provider;
    }

    public String getProviderOfferReference() {
        return providerOfferReference;
    }

    public void setProviderOfferReference(String providerOfferReference) {
        this.providerOfferReference = providerOfferReference;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public void setCheckIn(LocalDate checkIn) {
        this.checkIn = checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public void setCheckOut(LocalDate checkOut) {
        this.checkOut = checkOut;
    }

    public Integer getRoomsCount() {
        return roomsCount;
    }

    public void setRoomsCount(Integer roomsCount) {
        this.roomsCount = roomsCount;
    }

    public Integer getGuestsCount() {
        return guestsCount;
    }

    public void setGuestsCount(Integer guestsCount) {
        this.guestsCount = guestsCount;
    }

    public String getRoomDescription() {
        return roomDescription;
    }

    public void setRoomDescription(String roomDescription) {
        this.roomDescription = roomDescription;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getCancellationPolicy() {
        return cancellationPolicy;
    }

    public void setCancellationPolicy(String cancellationPolicy) {
        this.cancellationPolicy = cancellationPolicy;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getFetchedAt() {
        return fetchedAt;
    }

    @PrePersist
    public void onCreate() {
        if (fetchedAt == null) {
            fetchedAt = LocalDateTime.now(Clock.systemUTC());
        }
    }
}