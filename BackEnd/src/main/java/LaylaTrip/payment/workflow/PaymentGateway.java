package LaylaTrip.payment.workflow;

import java.math.BigDecimal;

public interface PaymentGateway {
    enum Outcome { SUCCEEDED, FAILED, UNKNOWN }

    String name();

    Outcome authorize(String reference, BigDecimal amount, String currency, boolean simulateFailure);

    // This implementation contract is for the local simulator. A remote gateway requires a
    // durable dispatch/reconciliation adapter before it can replace this implementation.
    Outcome reconcile(String reference);
}
