package LaylaTrip.provider;

import java.math.BigDecimal;
import java.util.Currency;

public final class ProviderMoney {
    private static final BigDecimal MAX = new BigDecimal("9999999999.99");

    private ProviderMoney() {}

    public static boolean fitsOfferStorage(BigDecimal amount, String code) {
        if (amount == null || code == null || !code.matches("[A-Z]{3}")) {
            return false;
        }
        try {
            int decimals = Currency.getInstance(code).getDefaultFractionDigits();
            return decimals >= 0 && amount.signum() >= 0 && amount.compareTo(MAX) <= 0
                    && amount.stripTrailingZeros().scale() <= Math.min(decimals, 2);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
