package com.laylatrip.transfer;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Public transfers search, popular airport routes, and quote verification endpoints
 * supporting EN/AR localization for LaylaTrip Transfers.
 */
@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    public record TransferVehicle(
            String id,
            String name,
            String nameAr,
            String vehicleClass,
            String categoryLabel,
            String categoryLabelAr,
            int maxPassengers,
            int maxLuggage,
            BigDecimal basePriceSar,
            String currency,
            int freeWaitingMinutes,
            boolean freeCancellation,
            boolean flightTracking,
            boolean meetAndGreet,
            String features,
            String featuresAr
    ) {}

    private static final List<TransferVehicle> FLEET = List.of(
            new TransferVehicle(
                    "trf_sedan_eco",
                    "Executive Sedan",
                    "سيدان تنفيذية",
                    "sedan",
                    "Standard Comfort",
                    "فئة مريحة",
                    3, 3, new BigDecimal("145.00"), "SAR",
                    60, true, true, true,
                    "AC • Wi-Fi • Bottled Water • 60m Free Wait",
                    "تكييف • واي فاي • مياه مجانية • انتظار 60 دقيقة"
            ),
            new TransferVehicle(
                    "trf_suv_family",
                    "Family Premium SUV",
                    "دفع رباعي عائلية",
                    "suv",
                    "Family & Space",
                    "عائلية واسعة",
                    6, 5, new BigDecimal("240.00"), "SAR",
                    60, true, true, true,
                    "Extra Luggage • Child Seat Ready • Meet & Greet",
                    "مساحة حقائب إضافية • جاهزة لمقعد الأطفال • استقبال بالمطار"
            ),
            new TransferVehicle(
                    "trf_van_vip",
                    "VIP Business Van",
                    "فان رجال الأعمال VIP",
                    "van",
                    "Group & VIP",
                    "مجموعات وVIP",
                    8, 8, new BigDecimal("330.00"), "SAR",
                    90, true, true, true,
                    "Mercedes V-Class / Similar • Wi-Fi • 90m Free Wait",
                    "مرسيدس V-Class أو ما يماثلها • واي فاي • انتظار 90 دقيقة"
            ),
            new TransferVehicle(
                    "trf_luxury_limo",
                    "First Class Chauffeur",
                    "ليموزين الدرجة الأولى",
                    "luxury",
                    "Ultra Luxury",
                    "فخامة فائقة",
                    3, 3, new BigDecimal("490.00"), "SAR",
                    90, true, true, true,
                    "S-Class / BMW 7 • Dedicated Chauffeur • Priority Curbside",
                    "مرسيدس S-Class • سائق خاص محترف • أولوية الاستقبال"
            )
    );

    private static final List<Map<String, Object>> POPULAR_ROUTES = List.of(
            Map.of("id", "rt-dxb", "pickup", "Dubai International (DXB)", "pickupAr", "مطار دبي الدولي (DXB)",
                    "dropoff", "Downtown Dubai / Marina", "dropoffAr", "وسط مدينة دبي / المارينا",
                    "city", "Dubai", "durationMins", 25, "startingPrice", 145, "currency", "SAR"),
            Map.of("id", "rt-ruh", "pickup", "King Khalid Intl (RUH)", "pickupAr", "مطار الملك خالد الدولي (RUH)",
                    "dropoff", "Olaya / KAFD Riyadh", "dropoffAr", "العليا / كافد الرياض",
                    "city", "Riyadh", "durationMins", 30, "startingPrice", 135, "currency", "SAR"),
            Map.of("id", "rt-jed", "pickup", "King Abdulaziz Intl (JED)", "pickupAr", "مطار الملك عبدالعزيز (JED)",
                    "dropoff", "Jeddah Corniche / Makkah", "dropoffAr", "كورنيش جدة / مكة المكرمة",
                    "city", "Jeddah", "durationMins", 35, "startingPrice", 160, "currency", "SAR"),
            Map.of("id", "rt-cai", "pickup", "Cairo International (CAI)", "pickupAr", "مطار القاهرة الدولي (CAI)",
                    "dropoff", "Zamalek / New Cairo", "dropoffAr", "الزمالك / القاهرة الجديدة",
                    "city", "Cairo", "durationMins", 35, "startingPrice", 110, "currency", "SAR"),
            Map.of("id", "rt-doh", "pickup", "Hamad International (DOH)", "pickupAr", "مطار حمد الدولي (DOH)",
                    "dropoff", "West Bay / The Pearl", "dropoffAr", "الخليج الغربي / اللؤلؤة",
                    "city", "Doha", "durationMins", 20, "startingPrice", 140, "currency", "SAR"),
            Map.of("id", "rt-hrg", "pickup", "Hurghada Intl (HRG)", "pickupAr", "مطار الغردقة الدولي (HRG)",
                    "dropoff", "El Gouna / Sahl Hasheesh", "dropoffAr", "الجونة / سهل حشيش",
                    "city", "Hurghada", "durationMins", 30, "startingPrice", 95, "currency", "SAR")
    );

    @GetMapping("/search")
    public Map<String, Object> searchGet(
            @RequestParam(defaultValue = "Dubai International (DXB)") String pickup,
            @RequestParam(defaultValue = "Downtown Dubai") String dropoff,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "2") int passengers,
            @RequestParam(defaultValue = "airport") String transferType,
            @RequestParam(defaultValue = "all") String vehicleClass,
            @RequestParam(defaultValue = "false") boolean freeCancellationOnly) {
        return performSearch(pickup, dropoff, date, passengers, transferType, vehicleClass, freeCancellationOnly);
    }

    @PostMapping("/search")
    public Map<String, Object> searchPost(@RequestBody Map<String, Object> body) {
        String pickup = String.valueOf(body.getOrDefault("pickup", "Dubai International (DXB)"));
        String dropoff = String.valueOf(body.getOrDefault("dropoff", "Downtown Dubai"));
        LocalDate date = body.containsKey("date") && body.get("date") != null && !String.valueOf(body.get("date")).isBlank()
                ? LocalDate.parse(String.valueOf(body.get("date")))
                : LocalDate.now().plusDays(7);
        int passengers = body.containsKey("passengers") ? Integer.parseInt(String.valueOf(body.get("passengers"))) : 2;
        String transferType = String.valueOf(body.getOrDefault("transferType", "airport"));
        String vehicleClass = String.valueOf(body.getOrDefault("vehicleClass", "all"));
        boolean freeCancel = Boolean.parseBoolean(String.valueOf(body.getOrDefault("freeCancellationOnly", "false")));
        return performSearch(pickup, dropoff, date, passengers, transferType, vehicleClass, freeCancel);
    }

    @GetMapping("/popular")
    public List<Map<String, Object>> popular() {
        return POPULAR_ROUTES;
    }

    @PostMapping("/quote")
    public Map<String, Object> quote(@RequestBody Map<String, Object> body) {
        String transferId = String.valueOf(body.getOrDefault("transferId", ""));
        int passengers = body.containsKey("passengers") ? Integer.parseInt(String.valueOf(body.get("passengers"))) : 2;
        String transferType = String.valueOf(body.getOrDefault("transferType", "airport"));

        TransferVehicle vehicle = FLEET.stream()
                .filter(v -> v.id().equals(transferId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transfer vehicle not found"));

        if (passengers > vehicle.maxPassengers()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Passenger count exceeds vehicle capacity (" + vehicle.maxPassengers() + ").");
        }

        BigDecimal multiplier = "chauffeur".equalsIgnoreCase(transferType)
                ? new BigDecimal("1.35")
                : "city".equalsIgnoreCase(transferType) ? new BigDecimal("1.15") : BigDecimal.ONE;
        BigDecimal total = vehicle.basePriceSar().multiply(multiplier).setScale(2, java.math.RoundingMode.HALF_UP);

        return Map.of(
                "valid", true,
                "transferId", vehicle.id(),
                "name", vehicle.name(),
                "nameAr", vehicle.nameAr(),
                "amount", total.toPlainString(),
                "currency", vehicle.currency(),
                "freeCancellation", vehicle.freeCancellation(),
                "freeWaitingMinutes", vehicle.freeWaitingMinutes(),
                "note", "Transfer quote verified. Final confirmation happens at checkout."
        );
    }

    private Map<String, Object> performSearch(
            String pickup, String dropoff, LocalDate date,
            int passengers, String transferType, String vehicleClass, boolean freeCancellationOnly) {
        if (pickup == null || pickup.isBlank() || dropoff == null || dropoff.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pickup and dropoff locations are required.");
        }
        if (passengers < 1 || passengers > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Passengers must be between 1 and 12.");
        }

        LocalDate effectiveDate = date != null ? date : LocalDate.now().plusDays(7);
        BigDecimal multiplier = "chauffeur".equalsIgnoreCase(transferType)
                ? new BigDecimal("1.35")
                : "city".equalsIgnoreCase(transferType) ? new BigDecimal("1.15") : BigDecimal.ONE;

        List<Map<String, Object>> results = FLEET.stream()
                .filter(v -> v.maxPassengers() >= passengers)
                .filter(v -> "all".equalsIgnoreCase(vehicleClass) || v.vehicleClass().equalsIgnoreCase(vehicleClass))
                .filter(v -> !freeCancellationOnly || v.freeCancellation())
                .map(v -> {
                    BigDecimal price = v.basePriceSar().multiply(multiplier).setScale(2, java.math.RoundingMode.HALF_UP);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", v.id());
                    item.put("name", v.name());
                    item.put("nameAr", v.nameAr());
                    item.put("vehicleClass", v.vehicleClass());
                    item.put("categoryLabel", v.categoryLabel());
                    item.put("categoryLabelAr", v.categoryLabelAr());
                    item.put("maxPassengers", v.maxPassengers());
                    item.put("maxLuggage", v.maxLuggage());
                    item.put("price", price);
                    item.put("currency", v.currency());
                    item.put("freeWaitingMinutes", v.freeWaitingMinutes());
                    item.put("freeCancellation", v.freeCancellation());
                    item.put("flightTracking", v.flightTracking());
                    item.put("meetAndGreet", v.meetAndGreet());
                    item.put("features", v.features());
                    item.put("featuresAr", v.featuresAr());
                    item.put("pickup", pickup);
                    item.put("dropoff", dropoff);
                    item.put("date", effectiveDate.toString());
                    item.put("transferType", transferType);
                    return item;
                })
                .toList();

        return Map.of(
                "source", "LAYLATRIP_TRANSFERS",
                "pickup", pickup,
                "dropoff", dropoff,
                "date", effectiveDate.toString(),
                "passengers", passengers,
                "transferType", transferType,
                "transfers", results
        );
    }
}
