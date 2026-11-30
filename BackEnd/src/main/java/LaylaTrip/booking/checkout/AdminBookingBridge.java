package LaylaTrip.booking.checkout;

import LaylaTrip.admin.AdminAccess;
import org.springframework.stereotype.Service;

@Service
public class AdminBookingBridge {
    private final AdminAccess access;
    private final UnifiedBookingService booking;
    AdminBookingBridge(AdminAccess access, UnifiedBookingService booking) { this.access=access; this.booking=booking; }

    public BookingResponse reconcile(long owner,long id) {
        access.require(AdminAccess.Permission.RECONCILE);
        return booking.reconcile(owner,id);
    }

    public BookingResponse cancel(long owner,long id,String quote,boolean charges) {
        access.require(AdminAccess.Permission.BOOKING_WRITE);
        return booking.cancel(owner,id,quote,charges);
    }
}
