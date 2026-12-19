package LaylaTrip.ai.assistant;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

final class SearchLimits {
    private static final String MONEY = "(usd|eur|egp|sar|aed|gbp|inr|دولار|جنيه إسترليني|جنيه استرليني|جنيه|ريال سعودي|درهم إماراتي|يورو|\\$|€|£|₹)";
    private static final String NUMBER = "([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)";
    private static final Pattern PRICE = Pattern.compile(MONEY+"\\s*"+NUMBER+"|"+NUMBER+"\\s*"+MONEY);
    private static final Pattern DIRECT = Pattern.compile("مباشر|بدون (?:أي توقف|توقف|ترانزيت)|من غير (?:توقف|ترانزيت)|\\b(?:direct|non[ -]?stop|no (?:stops?|layovers?|connections?))\\b|सीधी उड़ान");
    private static final Pattern ANY = Pattern.compile("غير مباشر|مش لازم مباشر|ترانزيت عادي|ينفع ترانزيت|allow (?:stops|connections)|stops (?:ok|allowed)|not necessarily direct");
    private static final Pattern CLEAR = Pattern.compile("بدون ميزانية|من غير ميزانية|أي سعر|no budget limit|any price");
    boolean direct;
    BigDecimal maximum;
    String currency;
    boolean cleared;

    void accept(String message) {
        StringBuilder normalized=new StringBuilder();
        for (char c:message.toLowerCase(Locale.ROOT).toCharArray()) {
            int digit=Character.digit(c,10);
            normalized.append(digit>=0 ? (char)('0'+digit) : c);
        }
        String text=normalized.toString().replace('٬',',').replace('٫','.')
                .replaceAll("[\\u064B-\\u065Fـ]","");
        if (ANY.matcher(text).find()) direct=false;
        else if (DIRECT.matcher(text).find()) direct=true;
        if (CLEAR.matcher(text).find()) {
            maximum=null;
            currency=null;
            cleared=true;
            return;
        }
        if (text.matches("(?s).*(?:per night|لليلة|في الليلة|لكل ليلة|ليلة واحدة بسعر|per person|للفرد).*")) { cleared=true; maximum=null; currency=null; return; }
        var match=PRICE.matcher(text);
        while (match.find()) {
            boolean prefix=match.group(1)!=null;
            String unit=match.group(prefix?1:4);
            BigDecimal value=new BigDecimal(match.group(prefix?2:3).replace(",",""));
            if (value.signum()<=0) continue;
            maximum=value;
            cleared=false;
            currency=switch(unit) {
                case "دولار","$" -> "USD";
                case "جنيه" -> "EGP";
                case "يورو","€" -> "EUR";
                case "ريال سعودي" -> "SAR";
                case "درهم إماراتي" -> "AED";
                case "جنيه إسترليني","جنيه استرليني","£" -> "GBP";
                case "₹" -> "INR";
                default -> unit.toUpperCase(Locale.ROOT);
            };
        }
    }

    boolean fits(BigDecimal amount,String unit) {
        return maximum==null || (currency.equalsIgnoreCase(unit) && amount!=null && amount.compareTo(maximum)<=0);
    }

    static boolean nonstop(int stops,List<Integer> slices) {
        return stops==0 && !slices.isEmpty() && new HashSet<>(slices).size()==slices.size();
    }

    static String hotelKey(String name,String address,String area,Object start,Object end,int rooms,String currency) {
        return String.join("|",name.strip(),Objects.toString(address,"").strip(),area,start.toString(),end.toString(),
                Integer.toString(rooms),currency).toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
    }
}
