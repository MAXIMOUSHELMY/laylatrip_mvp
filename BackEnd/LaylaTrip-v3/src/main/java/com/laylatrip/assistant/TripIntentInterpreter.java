package com.laylatrip.assistant;

import java.util.*;
import java.util.regex.*;

/**
 * Deterministic slot-update interpreter for the credential-free investor demo.
 * This deliberately does NOT claim unrestricted natural-language understanding.
 * Later, an LLM structured-output parser can produce the same slots after validation.
 */
final class TripIntentInterpreter {
    private static final Pattern CITY = Pattern.compile("(?iu)(?<![\\p{L}])(?:اسطنبول|دبي|لندن|القاهره|الرياض|جده|الدوحه|باريس|ابوظبي|مسقط|الغردقه|شرم الشيخ|مكه|المنامه|الكويت|istanbul|dubai|london|cairo|riyadh|jeddah|doha|paris|abu dhabi|muscat|hurghada|sharm el sheikh|makkah|manama|kuwait city|kuwait|dxb|ist|lhr|cai|ruh|jed|doh|cdg|auh|mct|hrg|ssh|bah|kwi)(?![\\p{L}])");
    private static final String C = "(اسطنبول|دبي|لندن|القاهره|الرياض|جده|الدوحه|باريس|ابوظبي|مسقط|الغردقه|شرم الشيخ|مكه|المنامه|الكويت|istanbul|dubai|london|cairo|riyadh|jeddah|doha|paris|abu dhabi|muscat|hurghada|sharm el sheikh|makkah|manama|kuwait city|kuwait|dxb|ist|lhr|cai|ruh|jed|doh|cdg|auh|mct|hrg|ssh|bah|kwi)";
    private static final Pattern TARGET_INSTEAD = Pattern.compile("(?iu)"+C+"\\s+(?:بدل|instead of|rather than)\\s+"+C);
    private static final Pattern FROM_TO_REPLACEMENT = Pattern.compile("(?iu)(?:غير|نغير|تغيير|switch|change)\\s*(?:الوجهه|الوجهة|destination|to)?\\s*(?:من|from)\\s+"+C+"\\s+(?:الي|الى|ل|to)\\s*"+C);
    private static final Pattern OLD_THEN_NEW = Pattern.compile("(?iu)(?:بدل|instead of)\\s+"+C+"[\\s،,:-]*(?:خلينا|عايز|نروح|روح|خليها|let's go to|go to|choose|make it|to|الي|الى|ل)\\s*"+C);
    private static final Pattern TARGET_MARKER = Pattern.compile("(?iu)(?:الي|الى|ل|to|in|visit|وجهتي|الوجهه|الوجهة|destination|خلينا|نروح|اروح|اسافر|روح|go to|switch to|change to)\\s*"+C);
    private static final Pattern FROM = Pattern.compile("(?iu)(?:^|\\s)(?:from|من)\\s+"+C);
    private static final Pattern DIGITS_DAYS = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:days?|يوم|ايام)");
    private static final Pattern DIGITS_NIGHTS = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:nights?|ليله|ليالي|ليال)");
    private static final Pattern DAY_DELTA = Pattern.compile("(?iu)(?:زود|زودلي|زودها|زودنا|increase|add|طول|طولها|قلل|نقص|shorten|reduce|remove)\\s*(?:المده|المدة|الاقامه|الاقامة|الرحله|الرحلة)?\\s*(?:ب|by|for)?\\s*(\\d+|يومين|ليلتين|يوم|ليله|one|two)\\s*(?:days?|nights?|ايام|يوم|ليالي|ليله)?");
    private static final Pattern BUDGET_INTRO = Pattern.compile("(?iu)(?:budget\\s*(?:is|of|to|:)?|ميزانيتي|ميزانيه|الميزانيه|بميزانيه|معايا|معيا|معي|الحد الاقصي|بحد اقصي|سقف الميزانيه|خلي الميزانيه|خليها)\\s*(?:حوالي|about|around|:|=)?\\s*([\\d,]+)\\s*(الف|k)?");
    private static final Pattern CURRENCY = Pattern.compile("(?iu)([\\d,]+)\\s*(الف|k)?\\s*(?:egp|جنيه|جنية|pounds?)");
    private static final Pattern NUM_PEOPLE = Pattern.compile("(?iu)(\\d{1,2})\\s*(?:travelers?|travellers?|people|persons?|adults?|مسافرين|مسافر|اشخاص|افراد|شخص|بالغين)");
    private static final Pattern WE_ARE = Pattern.compile("(?iu)(?:احنا|نحن|we are|we're|عددنا|هنكون|بقينا|هنبقي|خلينا)\\s+(\\d{1,2})(?!\\s*(?:يوم|ليله|الف|جنيه))");
    private static final Pattern ADD_PEOPLE = Pattern.compile("(?iu)(?:زود|ضيف|اضيف|add|bring)\\s+(\\d+|واحد|واحده|one)\\s*(?:مسافر|شخص|فرد|طفل|مسافرين|اشخاص|traveler|person|people|child)");
    private static final Pattern REMOVE_PEOPLE = Pattern.compile("(?iu)(?:قلل|شيل|احذف|remove)\\s+(\\d+|واحد|واحده|one)\\s*(?:مسافر|شخص|فرد|طفل|مسافرين|اشخاص|traveler|person|people|child)");

    record Result(GuidedDemoService.Context context, List<String> changedFields) {}
    static Result update(String message, GuidedDemoService.Context old) {
        var base = old == null ? new GuidedDemoService.Context("CAI", null, null, null, 1, null, "VALUE", false) : old;
        String raw = normalize(message);
        Set<String> changes = new LinkedHashSet<>();
        String origin = base.origin() == null ? "CAI" : base.origin();
        String destination = base.destination();
        Matcher from = FROM.matcher(raw);
        boolean replacement = TARGET_INSTEAD.matcher(raw).find() || FROM_TO_REPLACEMENT.matcher(raw).find() || OLD_THEN_NEW.matcher(raw).find();
        if (from.find() && !replacement && !raw.contains("غير الوجهه") && !raw.contains("change destination")) {
            String newOrigin = cityCode(from.group(1));
            if (newOrigin != null && !newOrigin.equals(origin)) { origin = newOrigin; changes.add("origin"); }
        }
        String newDestination = findDestination(raw, destination, origin);
        if (newDestination != null && !newDestination.equals(destination)) {
            destination = newDestination; changes.add("destination");
        }

        Integer days = base.days(), nights = base.nights();
        Integer explicitDays = number(DIGITS_DAYS, raw), explicitNights = number(DIGITS_NIGHTS, raw);
        // A relative instruction such as "زود 2 يوم" is a delta, NOT a new total of 2 days.
        boolean relativeDuration = Pattern.compile("(?iu)(?:زود|زودلي|زودها|زودنا|قلل|نقص|increase|add|shorten|reduce|remove)\\s*(?:المده|الاقامه|الرحله)?\\s*(?:ب|by|for)?\\s*(?:\\d+|يومين|ليلتين|يوم|ليله|one|two)\\s*(?:days?|nights?|ايام|يوم|ليالي|ليله)").matcher(raw).find();
        if (relativeDuration) { explicitDays = null; explicitNights = null; }
        if (explicitDays == null) {
            if (raw.matches(".*(?:لمده|مده|مدة|لـ|for)\\s*يومين.*") || raw.contains("two days") || (raw.contains("يومين") && !raw.matches(".*(?:زود|قلل|نقص)\\s*يومين.*"))) explicitDays=2;
            else if (raw.contains("تلات ايام") || raw.contains("ثلاث ايام") || raw.contains("ثلاثه ايام") || raw.contains("three days")) explicitDays=3;
            else if (raw.contains("اربع ايام") || raw.contains("four days")) explicitDays=4;
        }
        if (explicitNights == null) {
            if ((raw.contains("ليلتين") && !raw.matches(".*(?:زود|قلل|نقص)\\s*ليلتين.*")) || raw.contains("two nights")) explicitNights=2;
            else if (raw.contains("ليله واحده") || raw.contains("one night")) explicitNights=1;
        }
        // Most recent explicit duration overrides any prior duration, instead of mixing days from old context.
        if (explicitDays != null) { days=explicitDays; nights=Math.max(1, explicitDays-1); changes.add("duration"); }
        if (explicitNights != null) { nights=explicitNights; days=explicitNights+1; changes.add("duration"); }
        if (explicitDays == null && explicitNights == null) {
            Matcher delta = DAY_DELTA.matcher(raw);
            if (delta.find() && nights != null) {
                int count = value(delta.group(1));
                if (count > 0) {
                    int signed = count;
                    if (raw.substring(delta.start()).startsWith("قلل") || raw.substring(delta.start()).startsWith("نقص") || raw.substring(delta.start()).startsWith("shorten") || raw.substring(delta.start()).startsWith("reduce") || raw.substring(delta.start()).startsWith("remove")) signed=-count;
                    nights = Math.max(1, nights+signed);
                    days=nights+1; changes.add("duration");
                }
            }
        }

        int travelers = base.travelers() == null ? 1 : base.travelers();
        Integer people = number(NUM_PEOPLE, raw);
        if (people == null) people = number(WE_ARE, raw);
        if (people == null && (raw.contains("تلاته اشخاص") || raw.contains("ثلاثه اشخاص") || raw.contains("احنا تلاته") || raw.contains("بقينا تلاته") || raw.contains("we are three"))) people=3;
        if (people == null && (raw.contains("شخصين") || raw.contains("مسافرين اتنين") || raw.contains("اثنين مسافرين") || raw.contains("two people") || raw.contains("two travelers"))) people=2;
        if (people == null && (raw.contains("لوحدي") || raw.contains("alone") || raw.contains("solo trip") || raw.contains("بمفردي"))) people=1;
        if (people == null && hasPartner(raw)) {
            people=2;
            if (raw.contains("وطفلين") || raw.contains("و طفلين") || raw.contains("and two kids")) people+=2;
            else if (raw.contains("وابني") || raw.contains("وبنتي") || raw.contains("و طفل") || raw.contains("وولد") || raw.contains("وبنت") || raw.contains("and a child")) people+=1;
        }
        if (people != null) { if (travelers != people) changes.add("travelers"); travelers=people; }
        else {
            Matcher ad=ADD_PEOPLE.matcher(raw), rm=REMOVE_PEOPLE.matcher(raw);
            if (ad.find()) { travelers+=value(ad.group(1)); changes.add("travelers"); }
            else if (Pattern.compile("(?iu)(?:ضيف|زود|اضيف|add|bring)\\s+(?:مسافر|شخص|فرد|طفل|traveler|person|child)(?![\\p{L}])").matcher(raw).find()) {
                travelers++; changes.add("travelers");
            }
            else if (rm.find()) { travelers=Math.max(1, travelers-value(rm.group(1))); changes.add("travelers"); }
        }

        Long budget = parseBudget(raw);
        if (budget == null) budget = base.budgetEgp();
        else if (!budget.equals(base.budgetEgp())) changes.add("budget");
        boolean locked = base.budgetLocked() || fixedBudget(raw);
        if (base.budgetEgp()!=null && budget!=null && budget>base.budgetEgp() && !fixedBudget(raw)) locked=false;
        if (raw.contains("الميزانيه مرنه") || raw.contains("budget is flexible") || raw.contains("ممكن ازود الميزانيه")) locked=false;
        if (locked != base.budgetLocked()) changes.add("budgetLimit");
        String pref = preference(raw, base.preference());
        if (!pref.equals(base.preference())) changes.add("preference");
        return new Result(new GuidedDemoService.Context(origin, destination, days, nights,
                travelers, budget, pref, locked), List.copyOf(changes));
    }
    private static String findDestination(String q, String previous, String origin) {
        Matcher m=TARGET_INSTEAD.matcher(q);
        if (m.find()) return cityCode(m.group(1));
        m=FROM_TO_REPLACEMENT.matcher(q);
        if (m.find()) return cityCode(m.group(2));
        m=OLD_THEN_NEW.matcher(q);
        if (m.find()) return cityCode(m.group(2));
        // "مش دبي، اسطنبول" means Istanbul, while "لا تغير دبي" preserves Dubai.
        m=Pattern.compile("(?iu)(?:مش|مو|not|no)\\s+"+C+"[\\s،,.:-]+"+C).matcher(q);
        if (m.find()) return cityCode(m.group(2));
        if ((q.contains("بدل ") || q.contains("instead of ")) && previous != null) {
            String oldName=cityName(previous);
            if (oldName != null && q.contains("بدل "+oldName)) {
                for (Matcher cm=CITY.matcher(q);cm.find();) {
                    var candidate=cityCode(cm.group());
                    if (candidate!=null && !candidate.equals(previous)) return candidate;
                }
            }
        }
        m=TARGET_MARKER.matcher(q);
        String target=null;
        while(m.find()) { target=cityCode(m.group(1)); }
        if (target != null) return target;
        // A single unambiguous destination mention is enough, unless it's a departure location.
        Set<String> mentioned = new LinkedHashSet<>();
        for (m=CITY.matcher(q);m.find();) {
            String candidate=cityCode(m.group()); if(candidate!=null)mentioned.add(candidate);
        }
        if(mentioned.size()==1) {
            String only=mentioned.iterator().next();
            if ((q.contains("مش عايز اروح ") || q.contains("dont want to go ") || q.contains("do not want to go ")) && previous != null) return previous;
            if (Pattern.compile("(?iu)(?:from|من)\\s+"+C).matcher(q).find() && only.equals(origin)) return previous;
            return only;
        }
        return previous;
    }
    private static String cityName(String code) {
        return switch(code) {
            case "DXB" -> "دبي";
            case "IST" -> "اسطنبول";
            case "LHR" -> "لندن";
            case "CAI" -> "القاهره";
            case "RUH" -> "الرياض";
            case "JED" -> "جده";
            case "DOH" -> "الدوحه";
            case "CDG" -> "باريس";
            case "AUH" -> "ابوظبي";
            case "MCT" -> "مسقط";
            case "HRG" -> "الغردقه";
            case "SSH" -> "شرم الشيخ";
            case "MKX" -> "مكه";
            case "BAH" -> "المنامه";
            case "KWI" -> "الكويت";
            default -> null;
        };
    }
    private static String cityCode(String name) {
        if(name==null)return null;
        return switch(name.toLowerCase(Locale.ROOT)) {
            case "دبي","dubai","dxb"->"DXB";
            case "اسطنبول","istanbul","ist"->"IST";
            case "لندن","london","lhr"->"LHR";
            case "القاهره","cairo","cai"->"CAI";
            case "الرياض","riyadh","ruh"->"RUH";
            case "جده","jeddah","jed"->"JED";
            case "الدوحه","doha","doh"->"DOH";
            case "باريس","paris","cdg"->"CDG";
            case "ابوظبي","abu dhabi","auh"->"AUH";
            case "مسقط","muscat","mct"->"MCT";
            case "الغردقه","hurghada","hrg"->"HRG";
            case "شرم الشيخ","sharm el sheikh","ssh"->"SSH";
            case "مكه","makkah"->"MKX";
            case "المنامه","manama","bah"->"BAH";
            case "الكويت","kuwait city","kuwait","kwi"->"KWI";
            default->null;
        };
    }
    private static boolean hasPartner(String q) {
        return q.contains("مراتي") || q.contains("زوجتي") || q.contains("جوزي") || q.contains("زوجي") ||
                q.contains("my wife") || q.contains("my husband") || q.contains("couple") || q.contains("احنا الاتنين");
    }
    private static Long parseBudget(String q) {
        Matcher m=BUDGET_INTRO.matcher(q);
        if(!m.find())m=CURRENCY.matcher(q);
        if(!m.find(0))return null;
        try {
            long n=Long.parseLong(m.group(1).replace(",", ""));
            if(m.group(2)!=null)n=Math.multiplyExact(n,1000);
            return n>0 ? n : null;
        }catch(RuntimeException e){return null;}
    }
    private static boolean fixedBudget(String q) {
        return contains(q,"مش عايز ازود","مش هزود","مش هقدر ازود","مش عاوز ازود","ميزانيتي ثابته",
                "الميزانيه ثابته","ماتزودش","ما تزودش","من غير ما ازود","مش معايا غير","معايا بس",
                "budget is fixed","fixed budget","hard limit","can't increase","cannot increase","no more than","must stay within");
    }
    private static String preference(String q, String prev) {
        if(contains(q,"مش عايز غالي","مش عايز فاخر","ارخص","اوفر","اقل سعر","اقتصادي","cheap","cheapest","lowest","budget friendly","save money")) return "VALUE";
        if(contains(q,"فخم","خمس نجوم","luxury","premium"))return "PREMIUM";
        if(contains(q,"راحه","مريح","اريح","مباشر","بدون توقف","comfort","direct flight","nonstop"))return "COMFORT";
        if(contains(q,"متوازن","متوسط","balanced","middle"))return "BALANCED";
        return prev==null ? "VALUE":prev;
    }
    private static boolean contains(String s,String... phrases){for(var p:phrases)if(s.contains(p))return true;return false;}
    private static Integer number(Pattern p,String q){var m=p.matcher(q);if(!m.find())return null;try{return Integer.valueOf(m.group(1));}catch(Exception ex){return null;}}
    private static int value(String s) {if(s==null)return 0;return switch(s){case "يوم","ليله","one","واحد","واحده"->1;case "يومين","ليلتين","two"->2;default->{try{yield Integer.parseInt(s);}catch(Exception ex){yield 0;}}};}
    private static String normalize(String source){
        StringBuilder b=new StringBuilder();
        for (char ch : source.toLowerCase(Locale.ROOT).toCharArray()) {
            if(ch>='٠'&&ch<='٩')ch=(char)('0'+ch-'٠');
            if(ch>='۰'&&ch<='۹')ch=(char)('0'+ch-'۰');
            ch=switch(ch){case 'أ','إ','آ'->'ا';case 'ى'->'ي';case 'ة'->'ه';default->ch;};
            if(ch>='\u064b'&&ch<='\u065f')continue;
            b.append(ch);
        }
        return b.toString().replaceAll("\\s+"," ").trim();
    }
}
