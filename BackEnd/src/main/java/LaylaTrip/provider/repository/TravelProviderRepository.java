package LaylaTrip.provider.repository;

import LaylaTrip.provider.entity.TravelProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TravelProviderRepository
        extends JpaRepository<TravelProvider, Long> {

    List<TravelProvider> findByActiveTrue();

    List<TravelProvider> findByProviderType(String providerType);
}