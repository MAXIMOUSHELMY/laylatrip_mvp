package com.laylatrip.live;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.IntStream;

/** Supplier-backed searching & re-quoting. No synthetic inventory and no fake paid bookings. */
@RestController
@RequestMapping("/api/v1/live")
public class LiveSearchController {
    private final DuffelGateway supplier;
    public LiveSearchController(DuffelGateway supplier) { this.supplier = supplier; }

    public record FlightLeg(@NotBlank @Pattern(regexp="[A-Za-z]{3}") String origin,
                            @NotBlank @Pattern(regexp="[A-Za-z]{3}") String destination,
                            @NotNull @FutureOrPresent LocalDate departureDate) {}
    public record FlightSearch(@NotEmpty @Size(max=4) List<@Valid FlightLeg> legs,
                               @Min(1) @Max(9) int adults,
                               @Min(0) @Max(8) int children,
                               @Min(0) @Max(8) int infants,
                               String cabin, boolean directOnly) {}
    public record StaySearch(@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
                             @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
                             @NotNull @FutureOrPresent LocalDate checkIn,
                             @NotNull LocalDate checkOut,
                             @Min(1) @Max(9) int adults,
                             @Min(0) @Max(8) int children,
                             @Min(1) @Max(6) int rooms,
                             boolean freeCancellationOnly) {}

    @GetMapping("/status")
    public Map<String,Object> status() {
        return Map.of("liveSearchConfigured", supplier.configured(),
                "flightSearch", supplier.configured() ? "AVAILABLE_WITH_SUPPLIER_ACCESS" : "NEEDS_SUPPLIER_TOKEN",
                "staysSearch", supplier.configured() ? "REQUIRES_STAYS_ACCESS" : "NEEDS_SUPPLIER_TOKEN",
                "onlineBooking", "NOT_ENABLED", "payments", "NOT_ENABLED");
    }

    @PostMapping("/flights/search")
    public Map<String,Object> flights(@Valid @RequestBody FlightSearch req) {
        if (req.adults()+req.children()+req.infants()>9 || req.infants()>req.adults())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Up to 9 travelers; infants cannot exceed adults.");
        if (req.infants()>0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Infants require an accompanying adult reference. Infant booking is not enabled in this release.");
        String cabin=req.cabin()==null || req.cabin().isBlank() ? "economy" : req.cabin();
        if (!Set.of("economy","premium_economy","business","first").contains(cabin))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported cabin class.");
        for (FlightLeg leg:req.legs()) if(leg.origin().equalsIgnoreCase(leg.destination()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Origin and destination must differ.");
        for(int i=1;i<req.legs().size();i++) if(req.legs().get(i).departureDate().isBefore(req.legs().get(i-1).departureDate()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Trip legs must be in chronological order.");
        List<Map<String,String>> legs=req.legs().stream().map(l->Map.of(
                "origin",l.origin().toUpperCase(Locale.ROOT),"destination",l.destination().toUpperCase(Locale.ROOT),
                "departure_date",l.departureDate().toString())).toList();
        List<Map<String,String>> passengers=new ArrayList<>();
        IntStream.range(0,req.adults()).forEach(i->passengers.add(Map.of("type","adult")));
        IntStream.range(0,req.children()).forEach(i->passengers.add(Map.of("type","child")));
        IntStream.range(0,req.infants()).forEach(i->passengers.add(Map.of("type","infant_without_seat")));
        Map<String,Object> payload=new LinkedHashMap<>();
        payload.put("slices",legs);payload.put("passengers",passengers);payload.put("cabin_class",cabin);
        if(req.directOnly())payload.put("max_connections",0);
        JsonNode raw=supplier.post("/air/offer_requests?return_offers=true&supplier_timeout=12000", Map.of("data",payload));
        JsonNode data=raw.path("data");
        List<Map<String,Object>> results=new ArrayList<>();
        for(JsonNode offer:data.path("offers")) {
            String airline=offer.path("owner").path("name").asText("Airline");
            List<Map<String,Object>> segments=new ArrayList<>();
            List<Map<String,Object>> slices=new ArrayList<>();
            long totalMinutes=0;
            boolean checkedBaggage=true; boolean passengerData=false;
            for(JsonNode slice:offer.path("slices")) {
                List<Map<String,Object>> sliceSegments=new ArrayList<>();
                for(JsonNode s:slice.path("segments")) {
                    Map<String,Object> seg=new LinkedHashMap<>();
                    if(s.path("passengers").isEmpty()) checkedBaggage=false;
                    for(JsonNode passenger:s.path("passengers")) {
                        passengerData=true; boolean included=false;
                        for(JsonNode bag:passenger.path("baggages")) {
                            if("checked".equals(bag.path("type").asText()) && bag.path("quantity").asInt(0)>0) included=true;
                        }
                        if(!included) checkedBaggage=false;
                    }
                    seg.put("origin",s.path("origin").path("iata_code").asText(""));
                    seg.put("destination",s.path("destination").path("iata_code").asText(""));
                    seg.put("departingAt",s.path("departing_at").asText(""));
                    seg.put("arrivingAt",s.path("arriving_at").asText(""));
                    seg.put("operatingCarrier",s.path("operating_carrier").path("name").asText(airline));
                    seg.put("carrierCode",s.path("operating_carrier").path("iata_code").asText(""));
                    seg.put("flightNumber",s.path("marketing_carrier_flight_number").asText(""));
                    sliceSegments.add(seg);segments.add(seg);
                }
                long minutes=parseIsoMinutes(slice.path("duration").asText(""));
                totalMinutes+=minutes;
                Map<String,Object> sl=new LinkedHashMap<>();
                sl.put("origin",slice.path("origin").path("iata_code").asText(""));
                sl.put("destination",slice.path("destination").path("iata_code").asText(""));
                sl.put("durationMinutes",minutes);
                sl.put("stops",Math.max(0,sliceSegments.size()-1));
                sl.put("segments",sliceSegments);
                slices.add(sl);
            }
            Map<String,Object> item=new LinkedHashMap<>();
            item.put("id",offer.path("id").asText());item.put("airline",airline);
            item.put("carrierCode",offer.path("owner").path("iata_code").asText(""));
            item.put("amount",offer.path("total_amount").asText());
            item.put("currency",offer.path("total_currency").asText());
            item.put("expiresAt",offer.path("expires_at").asText(""));
            item.put("totalDurationMinutes",totalMinutes);
            item.put("checkedBaggage",checkedBaggage && passengerData);
            item.put("refundable",offer.path("conditions").path("refund_before_departure").path("allowed").asBoolean(false));
            item.put("changeable",offer.path("conditions").path("change_before_departure").path("allowed").asBoolean(false));
            item.put("slices",slices);
            item.put("segments",segments);results.add(item);
            if(results.size()>=60)break;
        }
        return Map.of("source","DUFFEL","liveMode",data.path("live_mode").asBoolean(false),
                "offers",results,"note","Supplier search only. Reprice before attempting a real booking.");
    }

    @GetMapping("/flights/offers/{offerId}")
    public Map<String,Object> flightOffer(@PathVariable String offerId) {
        validateId(offerId,"off_");
        JsonNode data=supplier.get("/air/offers/" + offerId + "?return_available_services=true").path("data");
        return Map.of("source","DUFFEL","offer",data,"note","Offer may change before ticketing.");
    }

    @PostMapping("/stays/search")
    public Map<String,Object> stays(@Valid @RequestBody StaySearch req) {
        if(!req.checkOut().isAfter(req.checkIn()) || req.checkOut().isAfter(req.checkIn().plusDays(99)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Check-out must be after check-in (max 99 nights).");
        if(req.checkIn().isAfter(LocalDate.now().plusDays(330)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Check-in is too far ahead.");
        if(req.children()>0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
            "Children's ages are required for accurate stay prices. Search adults only or add age selection.");
        Map<String,Object> location=Map.of("radius",10,
            "geographic_coordinates", Map.of("latitude",req.latitude(),"longitude",req.longitude()));
        List<Map<String,String>> guests=IntStream.range(0,req.adults())
                .mapToObj(i->Map.of("type","adult")).toList();
        Map<String,Object> payload=Map.of("location",location,"check_in_date",req.checkIn().toString(),
                "check_out_date",req.checkOut().toString(),"rooms",req.rooms(),"guests",guests,
                "free_cancellation_only",req.freeCancellationOnly());
        JsonNode data=supplier.post("/stays/search",Map.of("data",payload)).path("data");
        List<Map<String,Object>> results=new ArrayList<>();
        for(JsonNode item:data.path("results")) {
            JsonNode accom=item.path("accommodation");
            Map<String,Object> stay=new LinkedHashMap<>();
            stay.put("id",item.path("id").asText());
            stay.put("name",accom.path("name").asText("Accommodation"));
            stay.put("rating",accom.path("rating").asText(""));
            stay.put("amount",item.path("cheapest_rate_total_amount").asText(""));
            stay.put("currency",item.path("cheapest_rate_currency").asText(""));
            stay.put("checkIn",req.checkIn().toString());stay.put("checkOut",req.checkOut().toString());
            stay.put("description",accom.path("description").asText(""));
            stay.put("photoUrl",firstPhoto(accom.path("photos")));
            results.add(stay);if(results.size()>=60)break;
        }
        return Map.of("source","DUFFEL_STAYS","stays",results,
                "note","Hotel rates must be fetched and requoted before booking.");
    }

    @PostMapping("/stays/results/{searchResultId}/rates")
    public Map<String,Object> stayRates(@PathVariable String searchResultId) {
        validateId(searchResultId,"srr_");
        return Map.of("source","DUFFEL_STAYS","result",
                supplier.postEmpty("/stays/search_results/" + searchResultId + "/actions/fetch_all_rates").path("data"));
    }

    @PostMapping("/stays/quotes/{rateId}")
    public Map<String,Object> stayQuote(@PathVariable String rateId) {
        validateId(rateId,"rat_");
        return Map.of("source","DUFFEL_STAYS","quote",
                supplier.post("/stays/quotes",Map.of("data",Map.of("rate_id",rateId))).path("data"),
                "note","Final quote only. This does not create a hotel booking or collect money.");
    }

    /** Parses ISO-8601 durations such as PT2H35M returned by the supplier. Returns 0 if absent or malformed. */
    private static long parseIsoMinutes(String iso) {
        if(iso==null||iso.isBlank())return 0;
        try{return java.time.Duration.parse(iso).toMinutes();}catch(Exception e){return 0;}
    }
    private static String firstPhoto(JsonNode photos) {
        if(photos.isArray() && !photos.isEmpty()) {
            JsonNode first=photos.get(0);
            String url=first.isTextual()?first.asText():first.path("url").asText("");
            if(url.startsWith("https://"))return url;
        }
        return "";
    }
    private static void validateId(String id,String prefix) {
        if(!id.startsWith(prefix) || !id.matches("[a-zA-Z0-9_-]{5,100}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid supplier identifier.");
    }
}
