package com.laylatrip.assistant;

import com.laylatrip.catalog.CatalogService;
import com.laylatrip.catalog.Offer;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.*;
import org.springframework.stereotype.Service;

/** A transparent, deterministic fallback when no external LLM is configured. */
@Service
public class TripPlannerService {
    private static final Pattern DAYS = Pattern.compile("(?iu)(\\d{1,2})\\s*(days?|يوم|أيام|ايام)");
    private static final Pattern NIGHTS = Pattern.compile("(?iu)(\\d{1,2})\\s*(nights?|ليال[يي]|ليلة)");
    private static final Pattern BUDGET = Pattern.compile("(?iu)(?:budget\\s*(?:is|of|:)?|ميزانيتي|الميزانية|ميزانية|بميزانية)\\s*[:=]?\\s*([\\d,]+)");
    private static final Pattern EGP = Pattern.compile("(?iu)([\\d,]+)\\s*(?:EGP|جنيه|جنيها)");
    private static final Pattern TRAVELERS = Pattern.compile("(?iu)(\\d{1,2})\\s*(travelers?|travellers?|people|persons?|مسافرين|اشخاص|أشخاص)");
    private final CatalogService catalog;
    public TripPlannerService(CatalogService catalog) { this.catalog = catalog; }

    public record TripPlan(String origin, String destination, int days, int nights, int travelers,
            Long budgetEgp, Offer flight, Offer hotel, long flightTotalEgp, long hotelTotalEgp,
            long totalEgp, Long differenceToBudgetEgp, boolean withinBudget,
            String bookingNote) {}
    public record ChatResponse(String mode, String reply, List<Offer> offers, TripPlan plan) {}

    public ChatResponse plan(String message) {
        String q = message.toLowerCase(Locale.ROOT);
        String destination = destination(q);
        if (destination.isBlank()) {
            return new ChatResponse("RULE_BASED_DEMO", "Tell me where you want to go (Dubai, Istanbul, London or Cairo). Prices shown are illustrative.", List.of(), null);
        }
        String origin = origin(q);
        int nights = number(NIGHTS, q, -1);
        int days = number(DAYS, q, -1);
        if (nights < 0 && days > 0) nights = Math.max(0, days-1);
        if (days < 0 && nights >= 0) days = nights + 1;
        int travelers = Math.max(1, Math.min(9, TravelerCountParser.parse(q, null)));
        Long budget = budget(q);
        boolean hotelOnly = (q.contains("hotel") || q.contains("stay") || q.contains("فندق") || q.contains("فنادق"))
                && !(q.contains("flight") || q.contains("طيران") || q.contains("trip") || q.contains("travel") || q.contains("سافر") || q.contains("رحلة"));
        boolean flightOnly = (q.contains("flight") || q.contains("طيران"))
                && !(q.contains("hotel") || q.contains("stay") || q.contains("فندق") || q.contains("فنادق"));
        List<Offer> flights = hotelOnly ? List.of() : catalog.search("FLIGHT", destination, origin, "price").stream()
                .filter(f -> f.availability() >= travelers).toList();
        List<Offer> hotels = flightOnly ? List.of() : catalog.search("HOTEL", destination, "", "price");
        List<Offer> selected = new ArrayList<>();
        selected.addAll(flights.stream().limit(3).toList());
        selected.addAll(hotels.stream().limit(3).toList());
        if (flights.isEmpty() || hotels.isEmpty()) {
            String suffix = flights.isEmpty() && !hotelOnly ? " No matching demo flights from " + origin + "." : "";
            return new ChatResponse("RULE_BASED_DEMO", "These are sample offers for " + city(destination)
                  + ". Hotel rates are per night; flights per person. No live prices or bookings." + suffix, selected, null);
        }
        if (nights < 0) {
            return new ChatResponse("RULE_BASED_DEMO", "I found flights and hotels for " + city(destination)
                  + ". How many nights will you stay? I need that to calculate a meaningful trip total.", selected, null);
        }
        if (nights == 0 || nights > 60) {
            return new ChatResponse("RULE_BASED_DEMO", "Please choose 1–60 nights for a hotel stay.", selected, null);
        }
        Offer chosenFlight = null, chosenHotel = null;
        long lowest = Long.MAX_VALUE;
        for (Offer f : flights) for (Offer h : hotels) {
            long amount = f.price().longValueExact() * travelers + h.price().longValueExact() * nights;
            if (amount < lowest) { lowest = amount; chosenFlight = f; chosenHotel = h; }
        }
        long ft = chosenFlight.price().longValueExact() * travelers;
        long ht = chosenHotel.price().longValueExact() * nights;
        boolean within = budget == null || lowest <= budget;
        Long difference = budget == null ? null : budget - lowest;
        String reply = "The lowest-priced demo combination from " + origin + " to " + city(destination)
            + " is " + lowest + " EGP (flight " + ft + " EGP for " + travelers + " traveler(s) + hotel "
            + ht + " EGP for " + nights + " night(s)). "
            + (budget == null ? "Share your budget to compare." : within
                ? "That is " + difference + " EGP under your " + budget + " EGP budget."
                : "That exceeds your " + budget + " EGP budget by " + (-difference) + " EGP. You would need a cheaper offer, a shorter stay, or a higher budget.")
            + " DEMO only: " + (q.contains("from ") || q.contains("من ") ? "" : "Assumed departure from Cairo. ") + "Flights are illustrative one-way fares, hotel rates are per-night; taxes, dates and live availability are NOT verified. Never treat this as a confirmed reservation.";
        TripPlan plan = new TripPlan(origin, destination, days, nights, travelers, budget,
                chosenFlight, chosenHotel, ft, ht, lowest, difference, within,
                "Select each sample offer to make separate demo bookings. Real supplier booking and payment require live integrations and user approval.");
        return new ChatResponse("RULE_BASED_DEMO", reply, selected, plan);
    }
    private String origin(String q) {
        if (q.matches("(?s).*\\bfrom\\s+(?:cairo|cai)\\b.*") || q.contains("من القاهرة") || q.contains("من القاهره")) return "CAI";
        if (q.matches("(?s).*\\bfrom\\s+(?:dubai|dxb)\\b.*") || q.contains("من دبي")) return "DXB";
        return "CAI"; // Clearly surfaced as the assumption in the assistant response.
    }
    private String destination(String q) {
        Matcher to = Pattern.compile("(?iu)\\bto\\s+(dubai|istanbul|london|cairo|dxb|ist|lhr|cai)\\b").matcher(q);
        if (to.find()) return location(to.group(1));
        return location(q);
    }
    private String location(String q) {
        if (q.contains("dubai") || q.contains("دبي") || q.matches("(?s).*\\bdxb\\b.*")) return "DXB";
        if (q.contains("istanbul") || q.contains("اسطنبول") || q.contains("إسطنبول") || q.matches("(?s).*\\bist\\b.*")) return "IST";
        if (q.contains("london") || q.contains("لندن") || q.matches("(?s).*\\blhr\\b.*")) return "LHR";
        if (q.contains("cairo") || q.contains("القاهرة") || q.contains("القاهره") || q.matches("(?s).*\\bcai\\b.*")) return "CAI";
        return "";
    }
    private String city(String destination) { return switch (destination) {
       case "DXB" -> "Dubai"; case "IST" -> "Istanbul"; case "LHR" -> "London"; case "CAI" -> "Cairo"; default -> destination; }; }
    private int number(Pattern p, String q, int defaultValue) {
        Matcher m = p.matcher(q);
        if (!m.find()) return defaultValue;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ex) { return defaultValue; }
    }
    private Long budget(String q) {
        Matcher m = BUDGET.matcher(q);
        if (!m.find()) m = EGP.matcher(q);
        if (!m.find(0)) return null;
        try { long amount = Long.parseLong(m.group(1).replace(",", "")); return amount > 0 ? amount : null; }
        catch (NumberFormatException ex) { return null; }
    }
}
