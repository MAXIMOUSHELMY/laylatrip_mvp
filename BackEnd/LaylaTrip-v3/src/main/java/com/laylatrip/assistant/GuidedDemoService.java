package com.laylatrip.assistant;

import com.laylatrip.catalog.CatalogService;
import com.laylatrip.catalog.Offer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * A transparent, no-key *guided simulation* for an investor demonstration.
 * All prices and options come from CatalogService. This is NOT an LLM.
 * Conversation context is provided by the caller; no user chat history is stored on the server.
 */
@Service
public class GuidedDemoService {
    private static final Pattern DAYS = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:days?|يوم|ايام|أيام)");
    private static final Pattern NIGHTS = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:nights?|ليال[يي]?|ليلة|ليالي)");
    private static final Pattern PEOPLE = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:travelers?|travellers?|people|persons?|adults?|مسافرين|مسافر|اشخاص|أشخاص|افراد|أفراد)");
    private static final Pattern BUDGET = Pattern.compile("(?iu)(?:budget\\s*(?:is|of|:)?|ميزانيتي|الميزانية|ميزانية|بميزانية|معايا|الحد الاقصى|حد اقصى|حد أقصى|خليها|خلّيها)\\s*(?:حوالي|about|around|:|=)?\\s*([\\d,]+)\\s*(ألف|الف|k)?");
    private static final Pattern CURRENCY = Pattern.compile("(?iu)([\\d,]+)\\s*(ألف|الف|k)?\\s*(?:EGP|جنيه|جنية|جنيها|pounds?)");
    private static final Pattern TO_EN = Pattern.compile("(?iu)\\b(?:to|in|visit)\\s+(dubai|istanbul|london|cairo|dxb|ist|lhr|cai)\\b");
    private static final Pattern FROM_EN = Pattern.compile("(?iu)\\bfrom\\s+(cairo|dubai|istanbul|london|cai|dxb|ist|lhr)\\b");
    private final CatalogService catalog;
    public GuidedDemoService(CatalogService catalog) { this.catalog = catalog; }

    public record Context(String origin, String destination, Integer days, Integer nights,
                          Integer travelers, Long budgetEgp, String preference, boolean budgetLocked) {}
    public record Alternative(String label, String why, Offer flight, Offer hotel,
                              int nights, int travelers, long flightTotalEgp,
                              long hotelTotalEgp, long totalEgp, boolean withinBudget) {}
    public record GuidedResponse(String mode, String reply, List<Offer> offers,
                                 TripPlannerService.TripPlan plan, Context context,
                                 List<Alternative> alternatives, List<String> nextPrompts) {}
    private record Candidate(Offer flight, Offer hotel, long flightTotal, long hotelTotal, long total) {}

    public GuidedResponse guide(String message, Context prior) {
        if (message == null || message.isBlank()) return respond("Tell me where you'd like to go.", null, empty(), List.of(), List.of());
        String q = asciiDigits(message).toLowerCase(Locale.ROOT).replace('،', ' ');
        boolean arabic = q.codePoints().anyMatch(cp -> cp >= 0x0600 && cp <= 0x06ff);
        Context old = prior == null ? empty() : prior;
        // Apply only fields explicitly changed in the latest message; preserve the rest.
        // For investor demo: no cloud LLM / no arbitrary language understanding claimed.
        TripIntentInterpreter.Result update = TripIntentInterpreter.update(message, old);
        Context context = update.context();
        String origin = context.origin();
        String destination = context.destination();
        Integer days = context.days();
        Integer nights = context.nights();
        int travelers = context.travelers();
        Long budget = context.budgetEgp();
        String preference = context.preference();
        boolean budgetLocked = context.budgetLocked();
        boolean onlyRequested = containsAny(q, "only hotels", "hotels only", "only flights", "flights only", "فنادق بس", "طيران بس", "فندق فقط", "طيران فقط");
        boolean isHotelOnly = onlyRequested && containsAny(q, "hotel", "hotels", "فندق", "فنادق");
        boolean isFlightOnly = onlyRequested && !isHotelOnly;
        if (destination == null) return respond(arabic
                ? "تحب تسافر فين؟ جرب: عايز أسافر من القاهرة لدبي 5 أيام بميزانية ٢٠ ألف جنيه."
                : "Where would you like to go? Try: Cairo to Dubai for 5 days, budget 20,000 EGP.",
                null, context, List.of(), List.of("Cairo to Dubai, 5 days, budget 20000 EGP"));
        List<Offer> flights = catalog.search("FLIGHT", destination, origin, "price").stream()
                .filter(o -> o.availability() >= travelers).toList();
        List<Offer> hotels = catalog.search("HOTEL", destination, "", "price").stream()
                .filter(o -> o.availability() >= 1).toList();
        List<Offer> shown = new ArrayList<>();
        if (!isHotelOnly) shown.addAll(flights.stream().limit(3).toList());
        if (!isFlightOnly) shown.addAll(hotels.stream().limit(3).toList());
        if (isFlightOnly || isHotelOnly) return respond(arabic
                ? "دي عروض " + (isFlightOnly ? "الطيران" : "الفنادق") + " التجريبية المتاحة في الكتالوج. ممكن تجمعهم في خطة واحدة لو قلتلي عدد الأيام والميزانية."
                : "Here are curated demo " + (isFlightOnly ? "flights" : "hotels") + ". Ask for a full trip with nights and a budget to compare packages.",
                null, context, shown, List.of());
        if (flights.isEmpty() || hotels.isEmpty()) return respond(arabic
                ? "لسه مفيش عرض تجريبي بيجمع الطيران والفندق للوجهة دي من " + origin + ". جرب القاهرة إلى دبي أو إسطنبول."
                : "There isn't a complete sample flight + hotel combination from " + origin + " to " + city(destination) + ". Try Cairo to Dubai or Istanbul.",
                null, context, shown, List.of("Cairo to Dubai, 5 days, budget 20000 EGP"));
        if (nights == null) return respond(arabic
                ? "تمام، لقيت طيران وفنادق في " + city(destination) + ". هتقعد كام ليلة؟ لازم أعرف ده عشان أحسب إجمالي الفندق."
                : "I've found flights and hotels for " + city(destination) + ". How many nights will you stay? I need that to calculate your full cost.",
                null, context, shown, List.of(arabic ? "4 ليالي" : "4 nights"));
        if (nights < 1 || nights > 60 || travelers < 1 || travelers > 9) return respond(arabic
                ? "اختار من 1 إلى 60 ليلة ومن 1 إلى 9 مسافرين."
                : "Choose 1–60 nights and 1–9 travelers.", null, context, shown, List.of());

        List<Candidate> combinations = new ArrayList<>();
        for (Offer f : flights) for (Offer h : hotels) {
            long fTotal = f.price().longValueExact() * travelers;
            long hTotal = h.price().longValueExact() * nights;
            combinations.add(new Candidate(f, h, fTotal, hTotal, fTotal + hTotal));
        }
        combinations.sort(Comparator.comparingLong(Candidate::total));
        Candidate cheapest = combinations.get(0);
        Candidate comfort = combinations.stream().max(Comparator
                .comparingDouble((Candidate c) -> c.flight().rating() + c.hotel().rating())
                .thenComparingLong(Candidate::total)).orElse(cheapest);
        Candidate balanced = combinations.stream().filter(c -> !c.equals(cheapest) && !c.equals(comfort))
                .findFirst().orElse(cheapest);
        Candidate selected = cheapest;
        if ("COMFORT".equals(preference) || "PREMIUM".equals(preference)) {
            if (budget == null || comfort.total() <= budget) selected = comfort;
        } else if ("BALANCED".equals(preference) && (budget == null || balanced.total() <= budget)) selected = balanced;
        // Keep the cheapest quote as a fallback if the preferred one breaks the budget.
        boolean fits = budget == null || selected.total() <= budget;
        Long difference = budget == null ? null : budget - selected.total();
        TripPlannerService.TripPlan plan = new TripPlannerService.TripPlan(origin, destination, days, nights,
                travelers, budget, selected.flight(), selected.hotel(), selected.flightTotal(), selected.hotelTotal(),
                selected.total(), difference, fits, "DEMO checkout only; no real inventory, payment or ticketing.");
        var alternatives = new ArrayList<Alternative>();
        addUnique(alternatives, "Best value", "Lowest total sample price", cheapest, nights, travelers, budget);
        addUnique(alternatives, "Balanced", "A different flight + hotel combination", balanced, nights, travelers, budget);
        addUnique(alternatives, "Extra comfort", "Higher-rated sample offers", comfort, nights, travelers, budget);
        String choicesArabic = alternatives.size() == 1 ? "اختيار تجريبي واحد" :
                alternatives.size() == 2 ? "اختيارين تجريبيين" : alternatives.size() + " اختيارات تجريبية";
        String durationArabic = days == 1 ? "يوم واحد" : days == 2 ? "يومين" : days + " أيام";
        String passengersArabic = travelers == 1 ? "مسافر واحد" :
                travelers == 2 ? "مسافرين" : travelers + " مسافرين";
        String summary = arabic
            ? "لقيتلك " + choicesArabic + " لرحلة " + city(destination)
                + " لمدة " + durationArabic + "، لـ " + passengersArabic + ". الاقتراح الحالي " + selected.total()
                + " جنيه (طيران " + selected.flightTotal() + " + فندق " + selected.hotelTotal() + "). "
                + (budget == null ? "قولّي ميزانيتك عشان أقارنها." : fits ? "داخل الميزانية وباقي " + difference + " جنيه." : "أعلى من الميزانية بـ " + (-difference) + " جنيه.")
            : "I found " + alternatives.size() + " demo " + (alternatives.size() == 1 ? "option" : "options") + " for " + city(destination) + ", "
                + days + " days and " + travelers + " traveler(s). Suggested total: " + selected.total()
                + " EGP (flight " + selected.flightTotal() + " + hotel " + selected.hotelTotal() + "). "
                + (budget == null ? "Tell me your budget to compare." : fits ? "Within budget, leaving " + difference + " EGP." : "Over budget by " + (-difference) + " EGP.");
        List<String> followUps = arabic
                ? List.of("عايز الأرخص", "عايز راحة أكتر", "خلي الميزانية ٢٥ ألف")
                : List.of("Show cheaper options", "I prefer comfort", "Make my budget 25000 EGP");
        if (budgetLocked && budget != null && cheapest.total() > budget) {
            // Do not change the destination, travelers, length of stay or hard budget without consent.
            // All amounts are calculated from the existing fictional catalog; no offers are invented.
            long shortestSameCity = cheapest.flightTotal() + cheapest.hotel().price().longValueExact();
            Candidate alternate = null;
            String alternateDestination = null;
            for (Offer candidateFlight : catalog.search("FLIGHT", "", origin, "price")) {
                if (candidateFlight.availability() < travelers || candidateFlight.destination().equals(destination)) continue;
                for (Offer candidateHotel : catalog.search("HOTEL", candidateFlight.destination(), "", "price")) {
                    if (candidateHotel.availability() < 1) continue;
                    long flightCost = candidateFlight.price().longValueExact() * travelers;
                    long amount = flightCost + candidateHotel.price().longValueExact(); // 2 days / 1 night
                    if (amount <= budget && (alternate == null || amount < alternate.total())) {
                        alternate = new Candidate(candidateFlight, candidateHotel, flightCost,
                                candidateHotel.price().longValueExact(), amount);
                        alternateDestination = candidateFlight.destination();
                    }
                }
            }
            if (arabic) {
                summary = "فاهمك: الميزانية ثابتة عند " + budget + " جنيه لـ " + travelers
                        + " مسافر، ومش هزودها من نفسي. مفيش باقة تجريبية لـ " + city(destination)
                        + " لمدة " + days + " أيام ضمن المبلغ ده. أرخص اختيار " + cheapest.total()
                        + " جنيه، يعني زيادة " + (cheapest.total() - budget) + " جنيه. "
                        + "حتى لو قللنا الإقامة لليلة واحدة في نفس الوجهة، التكلفة "
                        + shortestSameCity + " جنيه" + (shortestSameCity > budget
                        ? " (برضه أعلى من الميزانية بـ " + (shortestSameCity - budget) + " جنيه). "
                        : " (داخل الميزانية، لكن هتحتاج توافق على تقليل المدة). ");
                if (alternate != null) summary += "لو ممكن تغيّر الوجهة والمدة، فيه بديل من نفس الكتالوج: "
                        + city(alternateDestination) + " لمدة يومين/ليلة واحدة لـ " + travelers + " مسافر بتكلفة "
                        + alternate.total() + " جنيه. مش هغيّر رحلتك إلا لما توافق. ";
                else summary += "ممكن نراجع مدة الرحلة أو وجهة مختلفة لو وافقت، لكن ما عنديش عرض مناسب مؤكد داخل ميزانيتك في الكتالوج الحالي. ";
                summary += "كلها أسعار DEMO لطيران ذهاب فقط وفندق؛ من غير عودة أو ضرائب أو توافر مباشر.";
            } else {
                summary = "Understood: your budget is fixed at " + budget + " EGP for " + travelers
                        + " travelers. There is no " + city(destination) + " " + days
                        + "-day sample package within it. The cheapest is " + cheapest.total()
                        + " EGP (" + (cheapest.total() - budget) + " EGP over). "
                        + "Even reducing the stay to one night costs " + shortestSameCity + " EGP. ";
                if (alternate != null) summary += "If you agree to change destination AND duration, "
                        + city(alternateDestination) + " for 2 days / 1 night costs " + alternate.total()
                        + " EGP for " + travelers + " travelers in the demo catalog. I will not change your trip without approval. ";
                else summary += "We could discuss a shorter stay or a different destination, but the current catalog has no verified within-budget substitute. ";
                summary += "DEMO one-way airfare and hotel only; return tickets, taxes and availability are excluded.";
            }
            String readableCurrent = city(destination);
            String readableAlternative = alternateDestination == null ? null : city(alternateDestination);
            followUps = readableAlternative == null ? (arabic
                    ? List.of("قلل الرحلة ليومين", "خلينا على نفس الوجهة")
                    : List.of("Shorten the trip to 2 days", "Keep my destination"))
                    : (arabic ? List.of("خلينا " + ("Istanbul".equals(readableAlternative) ? "إسطنبول" : readableAlternative) + " يومين بدل " + ("Dubai".equals(readableCurrent) ? "دبي" : readableCurrent), "خلينا على نفس الوجهة")
                              : List.of("Switch to " + readableAlternative + " for 2 days instead of " + readableCurrent, "Keep " + readableCurrent));
        } else {
            if (budgetLocked && budget != null && arabic) summary += " ملتزم بسقف الميزانية اللي حددته.";
            summary += arabic ? " الأسعار من كتالوج تجريبي، من غير توافر مباشر أو دفع حقيقي."
                              : " All offers are illustrative; no live availability, taxes or charges.";
        }
        return new GuidedResponse("GUIDED_INVESTOR_DEMO_NO_LLM", summary, shown, plan, context, alternatives, followUps);
    }

    private GuidedResponse respond(String reply, TripPlannerService.TripPlan plan, Context context,
                                   List<Offer> offers, List<String> prompts) {
        return new GuidedResponse("GUIDED_INVESTOR_DEMO_NO_LLM", reply, offers, plan, context, List.of(), prompts);
    }
    private static Context empty() { return new Context("CAI", null, null, null, 1, null, "VALUE", false); }
    private static void addUnique(List<Alternative> list, String label, String why, Candidate c,
                                  int nights, int travelers, Long budget) {
        if (list.stream().anyMatch(x -> x.flight().id().equals(c.flight().id()) && x.hotel().id().equals(c.hotel().id()))) return;
        list.add(new Alternative(label, why, c.flight(), c.hotel(), nights, travelers,
                c.flightTotal(), c.hotelTotal(), c.total(), budget == null || c.total() <= budget));
    }
    private static String asciiDigits(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i=0; i<value.length(); i++) {
            char c=value.charAt(i);
            if (c >= '٠' && c <= '٩') c=(char)('0' + c - '٠');
            else if (c >= '۰' && c <= '۹') c=(char)('0' + c - '۰');
            sb.append(c);
        }
        return sb.toString();
    }
    private static boolean containsAny(String text, String... strings) {
        for(String s: strings) if(text.contains(s)) return true;
        return false;
    }
    private static int number(Pattern p, String q, int defaultValue) {
        Matcher m = p.matcher(q);
        if (!m.find()) return defaultValue;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException e) { return defaultValue; }
    }
    private static int travelers(String q, Integer old) {
        return TravelerCountParser.parse(q, old);
    }
    private static Long budget(String q) {
        Matcher m=BUDGET.matcher(q);
        if (!m.find()) m=CURRENCY.matcher(q);
        if (!m.find(0)) return null;
        try {
            long base=Long.parseLong(m.group(1).replace(",", ""));
            boolean thousand=m.group(2)!=null;
            long n=Math.multiplyExact(base, thousand ? 1000 : 1);
            return n > 0 ? n : null;
        } catch (NumberFormatException | ArithmeticException e) { return null; }
    }
    private static boolean fixedBudgetIntent(String q) {
        String clean = q.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ى', 'ي').replaceAll("[\u064B-\u065F]", "")
                .replaceAll("\\s+", " ");
        return containsAny(clean, "مش عايز ازود", "مش هزود", "مش هقدر ازود",
                "مش عاوز ازود", "مش هزود", "ما تزودش", "ماتزودش",
                "ميزانيتي ثابته", "الميزانيه ثابته", "معايا بس", "معي بس",
                "من غير ما ازود", "مش معايا غير")
                || Pattern.compile("(?:معايا|معي)\\s+\\d+\\s*(?:الف|جنيه)?\\s+بس").matcher(clean).find()
                || containsAny(q, "can't increase", "cannot increase", "don't increase",
                "budget is fixed", "fixed budget", "hard limit", "no more than", "must stay within");
    }
    private static String preference(String q, String old) {
        if (containsAny(q, "luxury", "premium", "فاخر", "فخم", "خمس نجوم")) return "PREMIUM";
        if (containsAny(q, "comfort", "comfortable", "nonstop", "direct", "مريح", "مباشر", "راحة", "أريح", "اريح", "بدون توقف")) return "COMFORT";
        if (containsAny(q, "balanced", "balance", "متوازن", "متوسط")) return "BALANCED";
        if (containsAny(q, "cheapest", "cheaper", "cheap", "lowest", "ارخص", "أرخص", "اوفر", "أوفر", "اقتصادي")) return "VALUE";
        return old == null ? "VALUE" : old;
    }
    private static String origin(String q, String current) {
        Matcher m=FROM_EN.matcher(q);
        if(m.find()) return place(m.group(1));
        if (containsAny(q, "من القاهرة", "من القاهره")) return "CAI";
        if (q.contains("من دبي")) return "DXB";
        if (q.contains("من اسطنبول") || q.contains("من إسطنبول")) return "IST";
        return current == null || current.isBlank() ? "CAI" : current;
    }
    // When both old and new locations occur in a confirmation, prefer the stated NEW city.
    // For example, "إسطنبول بدل دبي" must mean Istanbul, not the first catalog city (Dubai).
    private static final Pattern REPLACE_CITY = Pattern.compile(
            "(?iu)(اسطنبول|دبي|لندن|القاهره|القاهرة|istanbul|dubai|london|cairo)\\s+"
            + "(?:بدل|instead of|rather than)\\s+"
            + "(?:اسطنبول|دبي|لندن|القاهره|القاهرة|istanbul|dubai|london|cairo)");
    private static final Pattern ARABIC_DESTINATION_MARKER = Pattern.compile(
            "(?iu)(?:الى|الي|ل)\\s*(اسطنبول|دبي|لندن|القاهره|القاهرة)");
    private static String normalizedArabic(String q) {
        return q.replace('أ','ا').replace('إ','ا').replace('آ','ا')
                .replace('ى','ي').replaceAll("[\u064B-\u065F]", "");
    }
    private static String destination(String q, String current, String origin) {
        String clean = normalizedArabic(q);
        Matcher replacement = REPLACE_CITY.matcher(clean);
        if (replacement.find()) return place(replacement.group(1));
        // Explicit approval can also be "بدل دبي، خلينا إسطنبول".
        if (clean.contains("بدل دبي") && clean.contains("اسطنبول")) return "IST";
        if (clean.contains("بدل اسطنبول") && clean.contains("دبي")) return "DXB";
        Matcher m=TO_EN.matcher(q);
        if (m.find()) return place(m.group(1));
        Matcher arabicTo = ARABIC_DESTINATION_MARKER.matcher(clean);
        String explicitTarget = null;
        while (arabicTo.find()) explicitTarget = place(arabicTo.group(1));
        if (explicitTarget != null) return explicitTarget;
        for (String alias : List.of("دبي", "اسطنبول", "إسطنبول", "لندن", "القاهرة", "القاهره")) {
            if (q.contains(alias) && !(q.contains("من " + alias) && locationMentions(q) == 1)) return place(alias);
        }
        for (String alias : List.of("dubai", "istanbul", "london", "cairo", "dxb", "ist", "lhr", "cai")) {
            if (Pattern.compile("\\b" + alias + "\\b").matcher(q).find() &&
                    !(q.contains("from " + alias) && locationMentions(q) == 1)) return place(alias);
        }
        return current;
    }
    private static int locationMentions(String q) {
        int count=0;
        for (String s: List.of("دبي", "اسطنبول", "إسطنبول", "لندن", "القاهرة", "القاهره", "dubai", "istanbul", "london", "cairo")) if(q.contains(s)) count++;
        return count;
    }
    private static String place(String s) {
        return switch(s.toLowerCase(Locale.ROOT)) {
            case "dubai", "dxb", "دبي" -> "DXB";
            case "istanbul", "ist", "اسطنبول", "إسطنبول" -> "IST";
            case "london", "lhr", "لندن" -> "LHR";
            case "cairo", "cai", "القاهرة", "القاهره" -> "CAI";
            default -> null;
        };
    }
    private static String city(String code) {
        return switch(code) { case "DXB" -> "Dubai"; case "IST" -> "Istanbul";
            case "LHR" -> "London"; case "CAI" -> "Cairo"; default -> code; };
    }
}
