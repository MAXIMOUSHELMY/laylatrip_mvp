package LaylaTrip.ai.assistant;

import LaylaTrip.flight.dto.FlightSearchRequest;
import LaylaTrip.flight.service.FlightSearchService;
import LaylaTrip.flight.service.FlightRevalidationService;
import LaylaTrip.hotel.dto.HotelSearchRequest;
import LaylaTrip.hotel.service.HotelSearchService;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.*;

@Component
class TravelTools {
    private final FlightSearchService flights;
    private final HotelSearchService hotels;
    private final FlightRevalidationService revalidation;
    private final ObjectMapper json;
    private final Validator validation;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    TravelTools(FlightSearchService flights,HotelSearchService hotels,FlightRevalidationService revalidation,
                ObjectMapper json,Validator validation,org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.flights=flights;this.hotels=hotels;this.revalidation=revalidation;this.json=json;this.validation=validation;this.jdbc=jdbc;
    }

    record Offer(String id,String type,String reference,BigDecimal amount,String currency,int stops,
                 BigDecimal stars, Object itinerary,Object charges,String area,
                 java.time.LocalDate start,java.time.LocalDate end) {}
    record Package(String flight,String hotel,BigDecimal total,String currency,boolean overBudget,
                   int connections,BigDecimal hotelStars) {}
    record Comparison(Package bestValue,Package comfort,int comparablePackages,
                      String scope) {}
    static class Evidence {
        final SearchLimits limits=new SearchLimits();
        final Set<String> hotelsSeen=new HashSet<>();
        boolean searched;
        final List<Offer> offers=new ArrayList<>();
        final List<Comparison> comparisons=new ArrayList<>();
        final List<Map<String,Object>> verifications=new ArrayList<>();
    }

    static final Set<String> ALLOWED=Set.of("search_flights","search_hotels","compare_packages","revalidate_flight");

    List<Map<String,Object>> definitions() {
        var string=Map.of("type","string");
        var integer=Map.of("type","integer");
        var ages=Map.of("type","array","items",integer);
        var flight=Map.ofEntries(Map.entry("origin",string),Map.entry("destination",string),
                Map.entry("departureDate",string),Map.entry("returnDate",string),Map.entry("adults",integer),
                Map.entry("minorAges",ages),Map.entry("cabinClass",string),Map.entry("maxConnections",integer));
        var rooms=Map.of("type","array","items",Map.of("type","object",
                "properties",Map.of("adults",integer,"children",ages),"required",List.of("adults"),"additionalProperties",false));
        var hotel=Map.of("city",string,"countryCode",string,"checkIn",string,"checkOut",string,
                "occupancies",rooms,"currency",string,"guestNationality",string,"limit",integer);
        return List.of(
                definition("search_flights","Search using explicit IATA codes, ISO dates and passenger ages.",flight,
                        List.of("origin","destination","departureDate","adults","cabinClass")),
                definition("search_hotels","Search using confirmed ISO dates, room occupancies, currency and nationality.",
                        hotel,List.of("city","countryCode","checkIn","checkOut","occupancies","currency","guestNationality")),
                definition("compare_packages","Compare only the current flight and hotel results in the supplied currency.",
                        Map.of("budget",Map.of("type","number"),"currency",string),List.of("budget","currency")),
                definition("revalidate_flight","Check a flight reference alias from results in the current turn.",
                        Map.of("id",string),List.of("id")));
    }

    private static Map<String,Object> definition(String name,String description,Map<String,?> fields,List<String> required) {
        return Map.of("type","function","name",name,"description",description,"strict",false,"parameters",
                Map.of("type","object","properties",fields,"required",required,"additionalProperties",false));
    }

    Object execute(long user,String name,String arguments,Evidence evidence) {
        if (!ALLOWED.contains(name) || arguments.length()>3000) throw new IllegalArgumentException();
        JsonNode args=json.readTree(arguments);
        if (!args.isObject()) throw new IllegalArgumentException();
        var schema=definitions().stream().filter(d->name.equals(d.get("name"))).findFirst().orElseThrow();
        validateShape(args,json.valueToTree(schema.get("parameters")));
        var limits=evidence.limits;
        if (name.equals("search_flights") && limits.direct)
            ((tools.jackson.databind.node.ObjectNode)args).put("maxConnections",0);
        int start=evidence.offers.size();
        switch(name) {
            case "search_flights" -> flights.search(validated(args,FlightSearchRequest.class),user).stream()
                    .filter(f -> limits.fits(f.totalPrice(),f.currency()))
                    .filter(f -> args.path("maxConnections").asInt(-1)!=0 || SearchLimits.nonstop(f.stops(),
                            f.segments().stream().map(segment -> segment.sliceOrder()).toList()))
                    .sorted(Comparator.comparing(f -> f.totalPrice())).limit(8).forEach(f ->
                    evidence.offers.add(new Offer(alias(evidence),"FLIGHT",f.providerOfferReference(),f.totalPrice(),f.currency(),
                            f.stops(),null,f.segments(),List.of(),area(f.destination()),f.arrivalAt().toLocalDate(),f.returnDate())));
            case "search_hotels" -> hotels.search(validated(args,HotelSearchRequest.class),user).stream()
                    .filter(h -> limits.fits(h.totalPrice(),h.currency()))
                    .sorted(Comparator.comparing(h -> h.totalPrice()))
                    .filter(h -> evidence.hotelsSeen.add(SearchLimits.hotelKey(h.hotelName(),h.address(),
                            area(h.city(),h.countryCode()),h.checkIn(),h.checkOut(),h.roomsCount(),h.currency())))
                    .limit(8).forEach(h ->
                    evidence.offers.add(new Offer(alias(evidence),"HOTEL",h.providerOfferReference(),h.totalPrice(),h.currency(),
                            0,h.starRating(),Map.of("name",h.hotelName(),"checkIn",h.checkIn(),"checkOut",h.checkOut(),
                            "rooms",h.roomsCount()),h.rooms(),area(h.city(),h.countryCode()),h.checkIn(),h.checkOut())));
            case "compare_packages" -> {
                var comparison=compare(evidence.offers,limits.maximum==null ? args.path("budget").decimalValue() : limits.maximum,
                        limits.maximum==null ? args.path("currency").asText() : limits.currency);
                evidence.comparisons.add(comparison);
                return comparison;
            }
            case "revalidate_flight" -> {
                var offer=evidence.offers.stream().filter(o->o.id.equals(args.path("id").asText()) && o.type.equals("FLIGHT"))
                        .findFirst().orElseThrow(IllegalArgumentException::new);
                Map<String,Object> current=new LinkedHashMap<>(revalidation.revalidate(offer.reference,user));
                current.remove("offerReference");
                var verified=Map.of("id",offer.id,"verified",current);
                evidence.verifications.add(verified);
                return verified;
            }
            default -> throw new IllegalArgumentException();
        }
        evidence.searched=true;
        // Supplier free text and provider references stay out of model input.
        return evidence.offers.subList(start,evidence.offers.size()).stream()
                .map(o->Map.of("id",o.id,"type",o.type,"amount",o.amount,"currency",o.currency,"stops",o.stops))
                .toList();
    }

    private static void validateShape(JsonNode value,JsonNode schema) {
        switch (schema.path("type").asText()) {
            case "object" -> {
                if (!value.isObject()) throw new IllegalArgumentException();
                JsonNode fields=schema.path("properties");
                for (var name : schema.path("required")) if (!value.has(name.asText())) throw new IllegalArgumentException();
                for (var entry : value.properties()) {
                    if (!fields.has(entry.getKey())) throw new IllegalArgumentException();
                    validateShape(entry.getValue(),fields.path(entry.getKey()));
                }
            }
            case "array" -> {
                if (!value.isArray() || value.size()>9) throw new IllegalArgumentException();
                for (var item:value) validateShape(item,schema.path("items"));
            }
            case "string" -> { if (!value.isTextual()) throw new IllegalArgumentException(); }
            case "integer" -> { if (!value.isIntegralNumber() || !value.canConvertToInt()) throw new IllegalArgumentException(); }
            case "number" -> { if (!value.isNumber()) throw new IllegalArgumentException(); }
            default -> throw new IllegalArgumentException();
        }
    }

    private String area(String airport) {
        return jdbc.query("""
                SELECT c.name,c.country_code FROM airports a JOIN cities c ON c.id=a.city_id WHERE a.iata_code=?
                """,(rs,row)->area(rs.getString(1),rs.getString(2)),airport).stream().findFirst().orElse(null);
    }

    private static String area(String city,String country) { return city.strip().toLowerCase(Locale.ROOT)+":"+country; }

    private <T> T validated(JsonNode args,Class<T> type) {
        T value=json.treeToValue(args,type);
        if (!validation.validate(value).isEmpty()) throw new IllegalArgumentException();
        return value;
    }

    private static String alias(Evidence data) { return "result-"+(data.offers.size()+1); }

    static Comparison compare(List<Offer> offers,BigDecimal budget,String currency) {
        if (!LaylaTrip.provider.ProviderMoney.fitsOfferStorage(budget,currency) || budget.signum()<=0)
            throw new IllegalArgumentException();
        List<Package> packages=new ArrayList<>();
        for(var flight:offers) {
            if (!flight.type.equals("FLIGHT") || !currency.equals(flight.currency)) continue;
            for(var hotel:offers) {
                if (!hotel.type.equals("HOTEL") || !currency.equals(hotel.currency) || flight.area==null
                        || !flight.area.equals(hotel.area) || !Objects.equals(flight.start,hotel.start)
                        || (flight.end!=null&&!flight.end.equals(hotel.end))) continue;
                BigDecimal total=flight.amount.add(hotel.amount);
                if (total.compareTo(budget)>0) continue;
                packages.add(new Package(flight.id,hotel.id,total,currency,false,
                        flight.stops,hotel.stars));
            }
        }
        Comparator<Package> price=Comparator.comparing(Package::total);
        Comparator<Package> comfort=Comparator.comparing(Package::overBudget)
                .thenComparingInt(Package::connections)
                .thenComparing(Package::hotelStars,Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(price);
        return new Comparison(packages.stream().min(price).orElse(null),packages.stream().min(comfort).orElse(null),
                packages.size(),"SUPPLIER_OFFER_TOTALS_ONLY_EXCLUDES_UNVERIFIED_CHARGES");
    }
}
