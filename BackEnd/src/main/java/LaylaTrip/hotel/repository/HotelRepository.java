package LaylaTrip.hotel.repository;

import LaylaTrip.hotel.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HotelRepository
        extends JpaRepository<Hotel, Long> {

    List<Hotel> findByCity_Id(Long cityId);
}