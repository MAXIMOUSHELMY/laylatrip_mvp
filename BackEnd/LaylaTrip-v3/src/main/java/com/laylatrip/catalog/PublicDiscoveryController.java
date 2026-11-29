package com.laylatrip.catalog;

import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Public discovery endpoints for deals and popular destinations
 * aligned with frontend homepage & discovery sections.
 */
@RestController
@RequestMapping("/api/v1")
public class PublicDiscoveryController {

    @GetMapping("/deals")
    public List<Map<String, Object>> deals(@RequestParam(defaultValue = "all") String category) {
        List<Map<String, Object>> all = List.of(
                Map.of("id", 1, "city", "Dubai", "title", "Dubai Luxury Weekender", "badge", "Hot Deal", "save", "-30%", "promoCode", "LAYLA20", "category", "luxury"),
                Map.of("id", 2, "city", "London", "title", "Riyadh to London", "badge", "Flash Sale", "save", "-30%", "promoCode", "LAYLA20", "category", "flights"),
                Map.of("id", 3, "city", "Hurghada", "title", "Hurghada Red Sea Escape", "badge", "Limited", "save", "-25%", "promoCode", "LAYLA20", "category", "gcc"),
                Map.of("id", 4, "city", "Cairo", "title", "Cairo Nile Stay", "badge", "Value Pick", "save", "-20%", "promoCode", "LAYLA20", "category", "luxury")
        );
        if ("all".equalsIgnoreCase(category)) {
            return all;
        }
        return all.stream()
                .filter(d -> category.equalsIgnoreCase(String.valueOf(d.get("category"))))
                .toList();
    }

    @GetMapping("/destinations/popular")
    public List<Map<String, Object>> popularDestinations() {
        return List.of(
                Map.of("id", 1, "name", "Dubai", "nameAr", "دبي", "country", "UAE", "iataCode", "DXB"),
                Map.of("id", 2, "name", "Riyadh", "nameAr", "الرياض", "country", "Saudi Arabia", "iataCode", "RUH"),
                Map.of("id", 3, "name", "Cairo", "nameAr", "القاهرة", "country", "Egypt", "iataCode", "CAI"),
                Map.of("id", 4, "name", "Hurghada", "nameAr", "الغردقة", "country", "Egypt", "iataCode", "HRG"),
                Map.of("id", 5, "name", "Doha", "nameAr", "الدوحة", "country", "Qatar", "iataCode", "DOH"),
                Map.of("id", 6, "name", "Istanbul", "nameAr", "إسطنبول", "country", "Turkey", "iataCode", "IST")
        );
    }

    @GetMapping("/activities")
    public List<Map<String, Object>> activities(@RequestParam(required = false) String city) {
        List<Map<String, Object>> all = List.of(
                Map.ofEntries(
                        Map.entry("id", "act-dxb-safari"), Map.entry("city", "Dubai"), Map.entry("cityAr", "دبي"),
                        Map.entry("title", "Premium Desert Safari & BBQ Dinner"), Map.entry("titleAr", "سفاري صحراوي فاخر وعشاء شواء"),
                        Map.entry("category", "Adventure"), Map.entry("categoryAr", "مغامرات"),
                        Map.entry("durationHours", 6), Map.entry("price", 295), Map.entry("currency", "SAR"), Map.entry("rating", 4.9)
                ),
                Map.ofEntries(
                        Map.entry("id", "act-cai-pyramids"), Map.entry("city", "Cairo"), Map.entry("cityAr", "القاهرة"),
                        Map.entry("title", "Giza Pyramids & Grand Egyptian Museum Tour"), Map.entry("titleAr", "جولة أهرامات الجيزة والمتحف المصري الكبير"),
                        Map.entry("category", "Culture"), Map.entry("categoryAr", "ثقافة وتاريخ"),
                        Map.entry("durationHours", 5), Map.entry("price", 210), Map.entry("currency", "SAR"), Map.entry("rating", 4.9)
                ),
                Map.ofEntries(
                        Map.entry("id", "act-ruh-edge"), Map.entry("city", "Riyadh"), Map.entry("cityAr", "الرياض"),
                        Map.entry("title", "Edge of the World Sunset Expedition"), Map.entry("titleAr", "رحلة حافة العالم وقت الغروب"),
                        Map.entry("category", "Adventure"), Map.entry("categoryAr", "مغامرات"),
                        Map.entry("durationHours", 7), Map.entry("price", 340), Map.entry("currency", "SAR"), Map.entry("rating", 4.8)
                ),
                Map.ofEntries(
                        Map.entry("id", "act-ist-bosphorus"), Map.entry("city", "Istanbul"), Map.entry("cityAr", "إسطنبول"),
                        Map.entry("title", "Bosphorus Sunset Yacht & Old City Walk"), Map.entry("titleAr", "جولة البوسفور والمدينة القديمة"),
                        Map.entry("category", "Sightseeing"), Map.entry("categoryAr", "معالم سياحية"),
                        Map.entry("durationHours", 4), Map.entry("price", 185), Map.entry("currency", "SAR"), Map.entry("rating", 4.8)
                )
        );
        if (city == null || city.isBlank() || "all".equalsIgnoreCase(city)) {
            return all;
        }
        String q = city.trim().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(a -> String.valueOf(a.get("city")).toLowerCase(Locale.ROOT).contains(q)
                        || String.valueOf(a.get("cityAr")).contains(city.trim()))
                .toList();
    }

    @GetMapping("/cruises")
    public List<Map<String, Object>> cruises(@RequestParam(required = false) String region) {
        List<Map<String, Object>> all = List.of(
                Map.of("id", "crs-arabian-gulf", "title", "7-Night Arabian Gulf Discovery", "titleAr", "رحلة بحرية 7 ليالٍ في الخليج العربي", "region", "GCC", "departurePort", "Dubai / Doha", "departurePortAr", "دبي / الدوحة", "nights", 7, "price", 3450, "currency", "SAR", "ship", "Layla Seas Explorer"),
                Map.of("id", "crs-red-sea", "title", "4-Night Red Sea & Hurghada Yacht Escape", "titleAr", "رحلة يخت 4 ليالٍ في البحر الأحمر والغردقة", "region", "Red Sea", "departurePort", "Jeddah / Hurghada", "departurePortAr", "جدة / الغردقة", "nights", 4, "price", 2190, "currency", "SAR", "ship", "Coral Crown Yacht"),
                Map.of("id", "crs-mediterranean", "title", "5-Night Istanbul & Aegean Islands", "titleAr", "5 ليالٍ إسطنبول وجزر بحر إيجه", "region", "Mediterranean", "departurePort", "Istanbul", "departurePortAr", "إسطنبول", "nights", 5, "price", 2890, "currency", "SAR", "ship", "Aegean Pearl")
        );
        if (region == null || region.isBlank() || "all".equalsIgnoreCase(region)) {
            return all;
        }
        String q = region.trim().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(c -> String.valueOf(c.get("region")).toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    @GetMapping("/packages")
    public List<Map<String, Object>> packages() {
        return List.of(
                Map.of("id", "pkg-dxb-4n", "city", "Dubai", "cityAr", "دبي", "title", "Flight + 4 Nights Address Downtown", "titleAr", "طيران + 4 ليالٍ في أدرس داون تاون", "nights", 4, "price", 3290, "currency", "SAR", "includes", "Flights • 5★ Hotel • Airport Transfer", "includesAr", "طيران • فندق 5 نجوم • توصيل مطار"),
                Map.of("id", "pkg-hrg-4n", "city", "Hurghada", "cityAr", "الغردقة", "title", "Cairo to Hurghada All-Inclusive Escape", "titleAr", "طيران + إقامة شاملة 4 ليالٍ في الغردقة", "nights", 4, "price", 1950, "currency", "SAR", "includes", "Flights • Beach Resort • All Meals", "includesAr", "طيران • منتجع شاطئي • وجبات شاملة"),
                Map.of("id", "pkg-ist-5n", "city", "Istanbul", "cityAr", "إسطنبول", "title", "5 Nights Bosphorus & City Break", "titleAr", "5 ليالٍ إطلالة البوسفور وإسطنبول", "nights", 5, "price", 2790, "currency", "SAR", "includes", "Flights • Boutique Hotel • Breakfast", "includesAr", "طيران • فندق بوتيك • إفطار يومي")
        );
    }
}
