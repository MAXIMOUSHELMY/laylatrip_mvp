/**
 * API Endpoints
 * Centralized endpoint URLs aligned with the LaylaTrip Spring Boot backend (/api).
 */

export const ENDPOINTS = {
  AUTH: {
    SIGNIN: '/auth/login',
    REGISTER: '/auth/register',
    REFRESH: '/auth/refresh',
    LOGOUT: '/auth/logout',
    ME: '/auth/me',
    VERIFY_REQUEST: '/account/verification/request',
    VERIFY_CONFIRM: '/account/verification/confirm',
    PASSWORD_RESET_REQUEST: '/auth/password-reset/request',
    PASSWORD_RESET_CONFIRM: '/auth/password-reset/confirm',
    GOOGLE_OAUTH: '/auth/oauth/google',
    GOOGLE_CALLBACK: '/auth/oauth/google/callback',
    APPLE_OAUTH: '/auth/oauth/apple',
    APPLE_CALLBACK: '/auth/oauth/apple/callback',
  },
  FLIGHTS: {
    SEARCH: '/flights/search',
    REVALIDATE: (reference) => `/flights/offers/${encodeURIComponent(reference)}/revalidate`,
    PRICE: '/flights/bookings/price',
    BOOK: '/flights/bookings',
  },
  HOTELS: {
    SEARCH: '/hotels/search',
    PREBOOK: '/hotels/prebook',
    PREBOOK_RECONCILE: '/hotels/prebook/reconcile',
    PRICE: '/hotels/bookings/price',
    BOOK: '/hotels/bookings',
  },
  BOOKINGS: {
    LIST: '/bookings',
    DETAILS: (bookingId) => `/bookings/${bookingId}`,
    HISTORY: (bookingId) => `/bookings/${bookingId}/history`,
    RECONCILE: (bookingId) => `/bookings/${bookingId}/reconcile`,
    CANCEL_QUOTE: (bookingId) => `/bookings/${bookingId}/cancellation-quote`,
    CANCEL: (bookingId) => `/bookings/${bookingId}/cancel`,
    PAYMENTS: (bookingId) => `/bookings/${bookingId}/payments`,
    PAYMENT_HISTORY: (bookingId) => `/bookings/${bookingId}/payments/history`,
    PAYMENT_RECONCILE: (bookingId) => `/bookings/${bookingId}/payments/reconcile`,
    PAYMENT_INTENT: (bookingId) => `/bookings/${bookingId}/payments/intent`,
    PAYMENT_OP: (bookingId, op) => `/bookings/${bookingId}/payments/${op}`,
  },
  TRAVELERS: {
    LIST: '/travelers',
    CREATE: '/travelers',
    DETAILS: (travelerId) => `/travelers/${travelerId}`,
    UPDATE: (travelerId) => `/travelers/${travelerId}`,
    DELETE: (travelerId) => `/travelers/${travelerId}`,
  },
  USER: {
    PROFILE: '/account/profile',
    SECURITY_HISTORY: '/account/security-history',
  },
  ASK_LAYLA: {
    CONVERSATIONS: '/ask-layla/conversations',
    MESSAGES: (conversationId) => `/ask-layla/conversations/${conversationId}/messages`,
    STREAM: (conversationId) => `/ask-layla/conversations/${conversationId}/stream`,
    PREFERENCES: '/ask-layla/preferences',
  },
  CHECKOUTS: {
    CREATE: '/checkouts',
    RESUME: '/checkouts/resume',
    DELETE: (id) => `/checkouts/${id}`,
    UNSUBSCRIBE: '/checkouts/unsubscribe',
  },
};

export default ENDPOINTS;
