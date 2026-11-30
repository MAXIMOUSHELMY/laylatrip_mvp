package LaylaTrip.hotel.entity;

import LaylaTrip.location.entity.City;
import LaylaTrip.provider.entity.TravelProvider;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "hotels")
public class Hotel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id")
    private TravelProvider provider;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String address;

    @Column(precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "provider_hotel_reference")
    private String providerHotelReference;

    public Hotel() {
    }

    public Long getId() {
        return id;
    }

    public City getCity() {
        return city;
    }

    public void setCity(City city) {
        this.city = city;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public String getProviderHotelReference() {
        return providerHotelReference;
    }

    public void setProviderHotelReference(String providerHotelReference) {
        this.providerHotelReference = providerHotelReference;
    }
}