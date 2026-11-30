package LaylaTrip.traveler.repository;

import LaylaTrip.traveler.entity.Traveler;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TravelerRepository
        extends JpaRepository<Traveler, Long> {

    List<Traveler> findByUserId(Long userId);
}