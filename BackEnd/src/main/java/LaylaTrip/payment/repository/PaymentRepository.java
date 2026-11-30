package LaylaTrip.payment.repository;

import LaylaTrip.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    List<Payment> findByBooking_Id(Long bookingId);

    List<Payment> findByStatus(String status);

    Optional<Payment> findByGatewayAndGatewayPaymentReference(
            String gateway,
            String gatewayPaymentReference
    );
}