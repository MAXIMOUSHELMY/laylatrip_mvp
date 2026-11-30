package LaylaTrip.location.repository;

import LaylaTrip.location.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {

    List<City> findByCountryCode(String countryCode);
}