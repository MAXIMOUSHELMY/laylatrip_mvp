package com.laylatrip.content;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SiteDestinationRepository extends JpaRepository<SiteDestination,Long> {
 List<SiteDestination> findByVisibleTrueOrderByDisplayOrderAsc();
}
