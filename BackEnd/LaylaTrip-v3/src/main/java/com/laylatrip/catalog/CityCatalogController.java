package com.laylatrip.catalog;

import java.util.*;
import org.springframework.web.bind.annotation.*;

/**
 * Public city and airport reference endpoints supporting bilingual (EN/AR)
 * autocomplete and coordinate resolution for hotel/flight searches.
 */
@RestController
@RequestMapping("/api/v1")
public class CityCatalogController {

    public record CityInfo(
            int id,
            String name,
            String nameAr,
            String country,
            String countryAr,
            String countryCode,
            String iataCode,
            double latitude,
            double longitude,
            String areas) {}

    public record AirportInfo(
            String iataCode,
            String name,
            String nameAr,
            String city,
            String cityAr,
            String countryCode) {}

    private static final List<CityInfo> CITIES = List.of(
            new CityInfo(1, "Dubai", "دبي", "United Arab Emirates", "الإمارات العربية المتحدة", "AE", "DXB", 25.2048, 55.2708, "Downtown Dubai • Palm Jumeirah • Marina"),
            new CityInfo(2, "Riyadh", "الرياض", "Saudi Arabia", "المملكة العربية السعودية", "SA", "RUH", 24.7136, 46.6753, "Olaya • Diplomatic Quarter • KAFD"),
            new CityInfo(3, "Jeddah", "جدة", "Saudi Arabia", "المملكة العربية السعودية", "SA", "JED", 21.4858, 39.1925, "Corniche • Al Shati • Obhur"),
            new CityInfo(4, "Cairo", "القاهرة", "Egypt", "مصر", "EG", "CAI", 30.0444, 31.2357, "Garden City • Zamalek • New Cairo"),
            new CityInfo(5, "Doha", "الدوحة", "Qatar", "قطر", "QA", "DOH", 25.2854, 51.5310, "West Bay • The Pearl • Souq Waqif"),
            new CityInfo(6, "Istanbul", "إسطنبول", "Turkey", "تركيا", "TR", "IST", 41.0082, 28.9784, "Bosphorus • Taksim • Sultanahmet"),
            new CityInfo(7, "London", "لندن", "United Kingdom", "المملكة المتحدة", "GB", "LHR", 51.5072, -0.1276, "Mayfair • Knightsbridge • Kensington"),
            new CityInfo(8, "Paris", "باريس", "France", "فرنسا", "FR", "CDG", 48.8566, 2.3522, "Champs-Élysées • Le Marais • Saint-Germain"),
            new CityInfo(9, "Abu Dhabi", "أبوظبي", "United Arab Emirates", "الإمارات العربية المتحدة", "AE", "AUH", 24.4539, 54.3773, "Yas Island • Saadiyat • Corniche"),
            new CityInfo(10, "Muscat", "مسقط", "Oman", "عُمان", "OM", "MCT", 23.5880, 58.3829, "Al Qurum • Al Mouj • Muttrah"),
            new CityInfo(11, "Hurghada", "الغردقة", "Egypt", "مصر", "EG", "HRG", 27.2579, 33.8116, "El Gouna • Sahl Hasheesh • Makadi Bay"),
            new CityInfo(12, "Sharm El Sheikh", "شرم الشيخ", "Egypt", "مصر", "EG", "SSH", 27.9158, 34.3299, "Naama Bay • Sharks Bay • Nabq"),
            new CityInfo(13, "Makkah", "مكة المكرمة", "Saudi Arabia", "المملكة العربية السعودية", "SA", "JED", 21.3891, 39.8579, "Al Haram • Ajyad • Aziziyah"),
            new CityInfo(14, "Manama", "المنامة", "Bahrain", "البحرين", "BH", "BAH", 26.2285, 50.5860, "Seef • Juffair • Bahrain Bay"),
            new CityInfo(15, "Kuwait City", "مدينة الكويت", "Kuwait", "الكويت", "KW", "KWI", 29.3759, 47.9774, "Salmiya • Sharq • Hawalli")
    );

    private static final List<AirportInfo> AIRPORTS = List.of(
            new AirportInfo("RUH", "King Khalid International", "مطار الملك خالد الدولي", "Riyadh", "الرياض", "SA"),
            new AirportInfo("JED", "King Abdulaziz International", "مطار الملك عبدالعزيز الدولي", "Jeddah", "جدة", "SA"),
            new AirportInfo("DXB", "Dubai International", "مطار دبي الدولي", "Dubai", "دبي", "AE"),
            new AirportInfo("AUH", "Zayed International", "مطار زايد الدولي", "Abu Dhabi", "أبوظبي", "AE"),
            new AirportInfo("DOH", "Hamad International", "مطار حمد الدولي", "Doha", "الدوحة", "QA"),
            new AirportInfo("KWI", "Kuwait International", "مطار الكويت الدولي", "Kuwait City", "الكويت", "KW"),
            new AirportInfo("BAH", "Bahrain International", "مطار البحرين الدولي", "Manama", "المنامة", "BH"),
            new AirportInfo("MCT", "Muscat International", "مطار مسقط الدولي", "Muscat", "مسقط", "OM"),
            new AirportInfo("CAI", "Cairo International", "مطار القاهرة الدولي", "Cairo", "القاهرة", "EG"),
            new AirportInfo("HRG", "Hurghada International", "مطار الغردقة الدولي", "Hurghada", "الغردقة", "EG"),
            new AirportInfo("SSH", "Sharm El Sheikh International", "مطار شرم الشيخ الدولي", "Sharm El Sheikh", "شرم الشيخ", "EG"),
            new AirportInfo("IST", "Istanbul Airport", "مطار إسطنبول", "Istanbul", "إسطنبول", "TR"),
            new AirportInfo("LHR", "London Heathrow", "مطار هيثرو لندن", "London", "لندن", "GB"),
            new AirportInfo("CDG", "Paris Charles de Gaulle", "مطار شارل ديغول", "Paris", "باريس", "FR")
    );

    @GetMapping("/cities")
    public List<CityInfo> cities(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            return CITIES;
        }
        String query = q.trim().toLowerCase(Locale.ROOT);
        return CITIES.stream()
                .filter(c -> c.name().toLowerCase(Locale.ROOT).contains(query)
                        || c.nameAr().contains(q.trim())
                        || c.country().toLowerCase(Locale.ROOT).contains(query)
                        || c.countryCode().toLowerCase(Locale.ROOT).contains(query)
                        || c.iataCode().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    @GetMapping("/airports")
    public List<AirportInfo> airports(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            return AIRPORTS;
        }
        String query = q.trim().toLowerCase(Locale.ROOT);
        return AIRPORTS.stream()
                .filter(a -> a.iataCode().toLowerCase(Locale.ROOT).contains(query)
                        || a.name().toLowerCase(Locale.ROOT).contains(query)
                        || a.city().toLowerCase(Locale.ROOT).contains(query)
                        || a.cityAr().contains(q.trim()))
                .toList();
    }

    public static Optional<CityInfo> findCityByName(String cityName) {
        if (cityName == null || cityName.isBlank()) return Optional.empty();
        String normalized = cityName.trim().toLowerCase(Locale.ROOT);
        return CITIES.stream()
                .filter(c -> c.name().toLowerCase(Locale.ROOT).equals(normalized)
                        || c.nameAr().equals(cityName.trim()))
                .findFirst();
    }
}
