/**
 * API Endpoints
 * Centralized endpoint URLs aligned with the Spring Boot backend schema.
 */

export const ENDPOINTS = {
  AUTH: {
    SIGNIN: '/auth/signin',
    REGISTER: '/auth/register',
    VERIFY_OTP: '/auth/verify-otp',
    RESEND_OTP: '/auth/resend-otp',
    SOCIAL: '/auth/social',
  },
  CITIES: {
    SEARCH: '/cities',
    AIRPORTS: '/airports',
  },
  FLIGHTS: {
    SEARCH: '/flights/search',
    TRENDING: '/flights/trending',
    REVALIDATE: '/flights/offers/revalidate',
  },
  HOTELS: {
    SEARCH: '/hotels/search',
    DETAILS: (hotelId) => `/hotels/${hotelId}`,
    OFFERS: (hotelId) => `/hotels/${hotelId}/offers`,
    REVALIDATE: '/hotels/offers/revalidate',
    FEATURED: '/hotels/featured',
  },
  TRANSFERS: {
    SEARCH: '/transfers/search',
    POPULAR: '/transfers/popular',
    QUOTE: '/transfers/quote',
  },
  DISCOVERY: {
    ACTIVITIES: '/activities',
    CRUISES: '/cruises',
    PACKAGES: '/packages',
  },
  BOOKINGS: {
    CREATE: '/bookings',
    LIST: '/bookings',
    DETAILS: (bookingId) => `/bookings/${bookingId}`,
  },
  PAYMENTS: {
    CREATE: '/payments',
    STATUS: (paymentId) => `/payments/${paymentId}`,
  },
  TRAVELERS: {
    LIST: '/travelers',
    CREATE: '/travelers',
    UPDATE: (travelerId) => `/travelers/${travelerId}`,
    DELETE: (travelerId) => `/travelers/${travelerId}`,
  },
  DEALS: {
    GET_ALL: '/deals',
  },
  DESTINATIONS: {
    POPULAR: '/destinations/popular',
  },
  USER: {
    PROFILE: '/user/profile',
  },
};

export default ENDPOINTS;
