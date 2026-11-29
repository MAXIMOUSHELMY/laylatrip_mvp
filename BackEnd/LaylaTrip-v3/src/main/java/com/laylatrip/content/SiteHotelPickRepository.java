package com.laylatrip.content;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SiteHotelPickRepository extends JpaRepository<SiteHotelPick,Long> {
 List<SiteHotelPick> findByVisibleTrueOrderByDisplayOrderAsc();
}
