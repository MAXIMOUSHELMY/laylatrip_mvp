package com.laylatrip.catalog;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
@org.springframework.context.annotation.Profile("!production")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.demo.enabled", havingValue="true")
@RestController @RequestMapping("/api/v1/catalog")
public class CatalogController {
 private final CatalogService catalog;
 public CatalogController(CatalogService catalog){this.catalog=catalog;}
 @GetMapping("/offers") public Map<String,Object> search(@RequestParam(defaultValue="ALL") String type,
   @RequestParam(defaultValue="") String destination,@RequestParam(defaultValue="") String origin,
   @RequestParam(defaultValue="price") String sort){return Map.of("mode","DEMO","offers",catalog.search(type,destination,origin,sort));}
 @GetMapping("/offers/{id}") public ResponseEntity<Offer> get(@PathVariable String id){return catalog.get(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());}
}
