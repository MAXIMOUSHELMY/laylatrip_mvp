package com.laylatrip.content;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;
/** Public editorial copy sourced from a relational database, not supplier pricing. */
@RestController @RequestMapping("/api/v1/content")
public class HomeContentController {
 private final SiteDestinationRepository destinations;
 private final SitePromotionRepository promotions;
 private final SiteHotelPickRepository hotelPicks;
 public HomeContentController(SiteDestinationRepository destinations, SitePromotionRepository promotions, SiteHotelPickRepository hotelPicks){this.destinations=destinations;this.promotions=promotions;this.hotelPicks=hotelPicks;}
 public record DestinationView(Long id,String city,String country,String slug,String code,String region,String imagePath) {}
 public record PromotionView(Long id,String title,String subtitle,String description,String badge,String destinationCode) {}
 public record HotelPickView(Long id,String city,String cityCode,String hotelName) {}
 public record HomeView(List<DestinationView> destinations,List<PromotionView> promotions,List<HotelPickView> hotelPicks) {}
 @GetMapping("/home")
 public HomeView home(){
   List<DestinationView> ds=destinations.findByVisibleTrueOrderByDisplayOrderAsc().stream()
      .map(d->new DestinationView(d.id,d.city,d.country,d.slug,d.airportCode,d.region,d.imagePath)).toList();
   List<PromotionView> ps=promotions.findByVisibleTrueOrderByDisplayOrderAsc().stream()
      .map(p->new PromotionView(p.id,p.title,p.subtitle,p.description,p.badge,p.destinationCode)).toList();
   List<HotelPickView> hs=hotelPicks.findByVisibleTrueOrderByDisplayOrderAsc().stream()
      .map(x->new HotelPickView(x.id,x.city,x.cityCode,x.hotelName)).toList();
   return new HomeView(ds,ps,hs);
 }
}
