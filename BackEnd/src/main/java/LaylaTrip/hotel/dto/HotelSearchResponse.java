package LaylaTrip.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HotelSearchResponse(

        String providerHotelReference,
        String providerOfferReference,

        String hotelName,
        String city,
        String countryCode,
        String address,

        BigDecimal starRating,
        String imageUrl,

        LocalDate checkIn,
        LocalDate checkOut,

        int roomsCount,
        int guestsCount,

        BigDecimal totalPrice,
        String currency,

        BigDecimal suggestedSellingPrice,

        List<RoomRate> rooms

) {

    public record RoomRate(

            String rateId,
            String roomName,
            int occupancyNumber,
            int adults,
            int children,
            String boardType,
            String boardName,
            String refundableTag,
            String cancellationPolicy,
            List<Fee> taxesAndFees

    ) {
    }

    public record Fee(

            BigDecimal amount,
            String currency,
            String description,
            boolean included

    ) {
    }
}