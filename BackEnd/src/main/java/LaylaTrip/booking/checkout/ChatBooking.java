package LaylaTrip.booking.checkout;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ChatBooking {
    private final UnifiedBookingService booking;
    private final CheckoutReminders checkout;

    ChatBooking(UnifiedBookingService booking,CheckoutReminders checkout) {
        this.booking=booking;this.checkout=checkout;
    }

    public UnifiedBookingService.BookReview review(long user,String type,BookingRequest request) {
        return booking.review(user,SandboxBookingProvider.Kind.valueOf(type),request);
    }

    public BookingResponse book(long user,String type,String key,BookingRequest request,UnifiedBookingService.BookReview review) {
        return booking.book(user,SandboxBookingProvider.Kind.valueOf(type),key,request,review);
    }

    public Object cancellation(long user,long id) {
        return java.util.Map.of("booking",booking.detail(user,id),"terms",booking.cancellationQuote(user,id));
    }

    public BookingResponse cancel(long user,long id,String quote,boolean charges) {
        return booking.cancel(user,id,quote,charges);
    }

    public BookingResponse detail(long user,long id) { return booking.detail(user,id); }

    public List<BookingResponse> bookings(long user,long before) { return booking.list(user,before); }

    public Object resume(long user,String token) { return checkout.resume(user,token); }
}
