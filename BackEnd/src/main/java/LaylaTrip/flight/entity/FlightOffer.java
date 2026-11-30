package LaylaTrip.flight.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import LaylaTrip.location.entity.Airport;
import LaylaTrip.provider.entity.TravelProvider;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Entity
@Table(name = "flight_offers")
public class FlightOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private TravelProvider provider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "origin_airport_id", nullable = false)
    private Airport originAirport;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_airport_id", nullable = false)
    private Airport destinationAirport;

    @Column(name = "provider_offer_reference", nullable = false)
    private String providerOfferReference;

    @Column(name = "departure_at", nullable = false)
    private LocalDateTime departureAt;

    @Column(name = "arrival_at", nullable = false)
    private LocalDateTime arrivalAt;

    @Column(name = "cabin_class", nullable = false, length = 50)
    private String cabinClass;

    @Column(name = "total_price", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3,
            columnDefinition = "CHAR(3)")
    private String currency;

    @Column(nullable = false)
    private Integer stops = 0;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "fetched_at")
    private LocalDateTime fetchedAt;
    @Column(name = "minor_ages", length = 80)
private String minorAges;

public String getMinorAges() {
    return minorAges;
}

public void setMinorAges(String minorAges) {
    this.minorAges = minorAges;
}

    @Column(name = "trip_type", nullable = false, length = 20)
    private String tripType = "ONE_WAY";

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Column(name = "adults_count")
    private Integer adultsCount;

    public FlightOffer() {
    }

    public Long getId() {
        return id;
    }

    public TravelProvider getProvider() {
        return provider;
    }

    public void setProvider(TravelProvider provider) {
        this.provider = provider;
    }

    public Airport getOriginAirport() {
        return originAirport;
    }

    public void setOriginAirport(Airport originAirport) {
        this.originAirport = originAirport;
    }

    public Airport getDestinationAirport() {
        return destinationAirport;
    }

    public void setDestinationAirport(Airport destinationAirport) {
        this.destinationAirport = destinationAirport;
    }

    public String getProviderOfferReference() {
        return providerOfferReference;
    }

    public void setProviderOfferReference(String providerOfferReference) {
        this.providerOfferReference = providerOfferReference;
    }

    public LocalDateTime getDepartureAt() {
        return departureAt;
    }

    public void setDepartureAt(LocalDateTime departureAt) {
        this.departureAt = departureAt;
    }

    public LocalDateTime getArrivalAt() {
        return arrivalAt;
    }

    public void setArrivalAt(LocalDateTime arrivalAt) {
        this.arrivalAt = arrivalAt;
    }

    public String getCabinClass() {
        return cabinClass;
    }

    public void setCabinClass(String cabinClass) {
        this.cabinClass = cabinClass;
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

    public Integer getStops() {
        return stops;
    }

    public void setStops(Integer stops) {
        this.stops = stops;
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

    public String getTripType() {
        return tripType;
    }

    public void setTripType(String tripType) {
        this.tripType = tripType;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public Integer getAdultsCount() {
        return adultsCount;
    }

    public void setAdultsCount(Integer adultsCount) {
        this.adultsCount = adultsCount;
    }

    @PrePersist
    public void onCreate() {
        if (fetchedAt == null) {
            fetchedAt = LocalDateTime.now(java.time.Clock.systemUTC());
        }
    }
}