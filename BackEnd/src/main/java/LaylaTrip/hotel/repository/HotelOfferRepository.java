package LaylaTrip.hotel.repository;

import LaylaTrip.hotel.entity.HotelOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.time.LocalDate;

public interface HotelOfferRepository
        extends JpaRepository<HotelOffer, Long> {

    List<HotelOffer> findByHotel_Id(Long hotelId);

    List<HotelOffer> findByProvider_Id(Long providerId);

    @Query("""
        SELECT h FROM HotelOffer h
        WHERE h.hotel.id = :hotelId
        AND h.checkIn = :checkIn
        AND h.checkOut = :checkOut
        """)
    List<HotelOffer> findOffersByDates(
            @Param("hotelId") Long hotelId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut
    );
}