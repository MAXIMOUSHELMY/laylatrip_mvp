import apiClient from './api';
import { ENDPOINTS } from './endpoints';

/**
 * HotelService
 * Handles hotel search, offer retrieval, and pre-booking price/availability revalidation
 * aligned with the backend HOTELS, HOTEL_OFFERS, and CITIES schema.
 */
export const hotelService = {
  /**
   * Search available hotels and offers.
   * Maps to backend query params derived from CITIES + HOTEL_OFFERS.
   *
   * @param {Object} params
   * @param {string} params.city - City name or ID (e.g. "Dubai")
   * @param {string} params.checkIn - ISO date YYYY-MM-DD
   * @param {string} params.checkOut - ISO date YYYY-MM-DD
   * @param {number} params.roomsCount - Number of rooms
   * @param {number} params.guestsCount - Total guests (adults + children)
   * @param {boolean} [params.freeCancellationOnly] - Filter offers with free cancellation policy
   * @param {number} [params.minRating] - Minimum hotel star/review rating
   * @param {string} [params.propertyType] - Optional UI filter: all | resorts | apartments
   * @param {boolean} [params.breakfastIncluded] - Optional UI filter
   * @param {string} [params.currency] - Display currency code (e.g. "SAR")
   */
  searchHotels(params) {
    return apiClient.get(ENDPOINTS.HOTELS.SEARCH, { params });
  },

  /**
   * Fetch hotel details and current offers for a specific hotel.
   * @param {number|string} hotelId
   */
  getHotelOffers(hotelId, params = {}) {
    return apiClient.get(ENDPOINTS.HOTELS.OFFERS(hotelId), { params });
  },

  /**
   * Revalidate offer price and availability before creating a PENDING booking.
   * Matches Step 5 of the backend Booking Flow ("Revalidate Price & Availability").
   *
   * @param {{ offerId: number|string, providerOfferReference?: string }} payload
   */
  revalidateOffer(payload) {
    return apiClient.post(ENDPOINTS.HOTELS.REVALIDATE, payload);
  },

  /**
   * Search cities for destination autocomplete (CITIES table).
   * @param {string} query
   */
  searchCities(query) {
    return apiClient.get(ENDPOINTS.CITIES.SEARCH, { params: { q: query } });
  },
};

export default hotelService;
