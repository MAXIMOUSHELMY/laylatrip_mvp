package LaylaTrip.finance;

import LaylaTrip.provider.ProviderMoney;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.List;

@Service
public class BookingFinance {
    private final JdbcTemplate jdbc;
    private final Environment configuration;

    public BookingFinance(JdbcTemplate jdbc, Environment configuration) {
        this.jdbc = jdbc;
        this.configuration = configuration;
    }

    public record Quote(String currency, BigDecimal supplierCost, BigDecimal markup, BigDecimal fee,
            BigDecimal discount, BigDecimal tax, BigDecimal additional, BigDecimal providerCommission,
            BigDecimal processingFee, BigDecimal sellingPrice) {}

    public record Report(String currency, BigDecimal simulatedCaptured, BigDecimal simulatedRefunded,
            BigDecimal simulatedNet, BigDecimal estimatedMarginBeforeUnverifiedCosts,
            BigDecimal estimatedGrossProfit, BigDecimal realRevenueRecognized,
            BigDecimal realizedProfitRecognized) {}

    public Quote quote(String kind, BigDecimal cost, String currency) {
        String prefix = "app.finance." + kind.toLowerCase(java.util.Locale.ROOT) + ".";
        String fixed = prefix + currency + ".";
        try {
            int decimals = Math.min(2, Currency.getInstance(currency).getDefaultFractionDigits());
            var approved = jdbc.query("""
                    SELECT percentage,fixed_markup,fee,discount FROM finance_rule_versions
                    WHERE kind=? AND currency=? AND state='ACTIVE'
                    """, (rs,row) -> new BigDecimal[]{rs.getBigDecimal(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getBigDecimal(4)},
                    kind,currency).stream().findFirst().orElse(null);
            BigDecimal rate = approved == null ? configured(prefix + "markup-percent", BigDecimal.ZERO) : approved[0];
            BigDecimal markup = cost.multiply(rate.movePointLeft(2)).add(approved == null ? configured(fixed + "markup", BigDecimal.ZERO) : approved[1])
                    .setScale(decimals, RoundingMode.UNNECESSARY);
            BigDecimal fee = approved == null ? configured(fixed + "service-fee", BigDecimal.ZERO) : approved[2];
            BigDecimal discount = approved == null ? configured(fixed + "discount", BigDecimal.ZERO) : approved[3];
            BigDecimal tax = configured(fixed + "tax", BigDecimal.ZERO);
            BigDecimal additional = configured(fixed + "additional-charge", BigDecimal.ZERO);
            BigDecimal commission = configured(fixed + "provider-commission", null);
            BigDecimal processing = configured(fixed + "processing-fee", null);
            BigDecimal selling = cost.add(markup).add(fee).add(tax).add(additional).subtract(discount);
            for (BigDecimal value : List.of(cost, markup, fee, discount, tax, additional, selling)) {
                if (!ProviderMoney.fitsOfferStorage(value, currency)) throw new ArithmeticException();
            }
            if ((commission != null && !ProviderMoney.fitsOfferStorage(commission, currency)) ||
                    (processing != null && !ProviderMoney.fitsOfferStorage(processing, currency)) ||
                    rate.signum() < 0 || selling.signum() <= 0) throw new ArithmeticException();
            return new Quote(currency, cost, markup, fee, discount, tax, additional, commission, processing, selling);
        } catch (ArithmeticException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Pricing configuration cannot represent this quote");
        }
    }

    private BigDecimal configured(String key, BigDecimal fallback) {
        return configuration.getProperty(key, BigDecimal.class, fallback);
    }

    public void snapshot(long id, Quote q) {
        jdbc.update("""
                INSERT INTO booking_financial_snapshots(booking_id,currency,supplier_quote,markup,service_fee,
                    discount,tax,additional_charge,provider_commission,processing_fee,selling_price)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """, id, q.currency(), q.supplierCost(), q.markup(), q.fee(), q.discount(), q.tax(),
                q.additional(), q.providerCommission(), q.processingFee(), q.sellingPrice());
    }

    public BigDecimal supplierQuote(long id, BigDecimal legacy) {
        return jdbc.query("SELECT supplier_quote FROM booking_financial_snapshots WHERE booking_id=?",
                (rs, row) -> rs.getBigDecimal(1), id).stream().findFirst().orElse(legacy);
    }

    public List<Report> report() { return report(null,null,null); }

    public List<Report> report(java.time.LocalDate from, java.time.LocalDate to, String currency) {
        return jdbc.query("""
                WITH per_payment AS (
                    SELECT p.id,p.currency,p.booking_id,p.amount,
                      COALESCE((SELECT SUM(r.amount) FROM refunds r WHERE r.payment_id=p.id
                                AND r.status='SIMULATED_REFUNDED'),0) AS refunded
                    FROM payments p
                    WHERE (CAST(? AS timestamp) IS NULL OR p.created_at>=?)
                        AND (CAST(? AS timestamp) IS NULL OR p.created_at<?)
                        AND (CAST(? AS text) IS NULL OR p.currency=?)
                        AND p.gateway='SANDBOX_SIMULATED' AND p.status IN
                        ('SIMULATED_CAPTURED','SIMULATED_PARTIALLY_REFUNDED','SIMULATED_REFUNDED','SIMULATED_CANCELED')
                )
                SELECT p.currency,SUM(p.amount) AS captured,SUM(p.refunded) AS refunded,
                    SUM(p.amount-p.refunded) AS net,
                    CASE WHEN COUNT(f.booking_id)=COUNT(*) THEN
                        SUM(p.amount-p.refunded-f.tax-f.supplier_quote) END AS preliminary,
                    CASE WHEN COUNT(f.processing_fee)=COUNT(*) AND COUNT(f.provider_commission)=COUNT(*) THEN
                        SUM(p.amount-p.refunded-f.tax-f.supplier_quote+f.provider_commission-f.processing_fee)
                    END AS estimated
                FROM per_payment p LEFT JOIN booking_financial_snapshots f ON f.booking_id=p.booking_id
                GROUP BY p.currency ORDER BY p.currency
                """, (rs, row) -> new Report(rs.getString("currency"), rs.getBigDecimal("captured"),
                rs.getBigDecimal("refunded"), rs.getBigDecimal("net"), rs.getBigDecimal("preliminary"),
                rs.getBigDecimal("estimated"), BigDecimal.ZERO, BigDecimal.ZERO),
                from == null ? null : from.atStartOfDay(), from == null ? null : from.atStartOfDay(),
                to == null ? null : to.atStartOfDay(), to == null ? null : to.atStartOfDay(), currency, currency);
    }
}
