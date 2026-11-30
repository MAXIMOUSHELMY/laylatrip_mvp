package LaylaTrip.payment.workflow;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
final class SimulatedPaymentGateway implements PaymentGateway {
    @Override public String name() { return "SANDBOX_SIMULATED"; }

    @Override
    public Outcome authorize(String reference, BigDecimal amount, String currency, boolean simulateFailure) {
        return simulateFailure ? Outcome.FAILED : Outcome.SUCCEEDED;
    }

    @Override
    public Outcome reconcile(String reference) {
        return Outcome.UNKNOWN;
    }
}
