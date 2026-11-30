import apiClient from './api';
import { ENDPOINTS } from './endpoints';

const CITY_COUNTRY_CODES = {
  dubai: 'AE',
  'abu dhabi': 'AE',
  riyadh: 'SA',
  jeddah: 'SA',
  dammam: 'SA',
  makkah: 'SA',
  madinah: 'SA',
  cairo: 'EG',
  hurghada: 'EG',
  'sharm el sheikh': 'EG',
  doha: 'QA',
  kuwait: 'KW',
  'kuwait city': 'KW',
  manama: 'BH',
  muscat: 'OM',
  istanbul: 'TR',
  london: 'GB',
  paris: 'FR',
  barcelona: 'ES',
  madrid: 'ES',
  amman: 'JO',
};

function resolveCountryCode(city = '') {
  const normalized = city.trim().toLowerCase();
  return CITY_COUNTRY_CODES[normalized] || 'AE';
}

/**
 * HotelService
 * Aligned with POST /api/hotels/search, /api/hotels/prebook, /api/hotels/bookings.
 */
export const hotelService = {
  searchHotels(params) {
    const adults = Math.max(1, Number(params.guestsCount || params.adultsCount || 2));
    return apiClient.post(ENDPOINTS.HOTELS.SEARCH, {
      city: params.city || 'Dubai',
      countryCode: params.countryCode || resolveCountryCode(params.city),
      checkIn: params.checkIn,
      checkOut: params.checkOut,
      currency: params.currency || 'SAR',
      guestNationality: params.guestNationality || 'SA',
      limit: params.limit || 20,
      occupancies: Array.from({ length: Math.max(1, Number(params.roomsCount || 1)) }, () => ({
        adults,
        children: [],
      })),
    });
  },

  revalidateOffer(payload) {
    return apiClient.post(ENDPOINTS.HOTELS.PREBOOK, {
      offerReference: payload.providerOfferReference || payload.offerId,
    });
  },

  priceHotelBooking(prebookSessionId) {
    return apiClient.post(ENDPOINTS.HOTELS.PRICE, { prebookSessionId });
  },

  createHotelBooking(payload, idempotencyKey) {
    return apiClient.post(ENDPOINTS.HOTELS.BOOK, payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  },
};

export default hotelService;
