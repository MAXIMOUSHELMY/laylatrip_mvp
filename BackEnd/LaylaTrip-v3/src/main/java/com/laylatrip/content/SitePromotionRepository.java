package com.laylatrip.content;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SitePromotionRepository extends JpaRepository<SitePromotion,Long> {
 List<SitePromotion> findByVisibleTrueOrderByDisplayOrderAsc();
}
