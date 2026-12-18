import axios from 'axios';
import { ENDPOINTS } from './endpoints';

/**
 * Centralized Axios instance for LaylaTrip API.
 * Uses environment variable REACT_APP_API_URL or defaults to http://localhost:8080/api.
 */
const BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 60000,
});

let refreshPromise = null;

// Request interceptor: attach bearer token if available
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('authToken');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor: handle single-flight 401 refresh and unify error envelope
apiClient.interceptors.response.use(
  (response) => response.data,
  async (error) => {
    const originalRequest = error.config;
    const status = error.response?.status;

    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !originalRequest.url?.includes('/auth/login') &&
      !originalRequest.url?.includes('/auth/refresh')
    ) {
      const refreshToken = localStorage.getItem('refreshToken');
      if (refreshToken) {
        originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = axios
              .post(`${BASE_URL}${ENDPOINTS.AUTH.REFRESH}`, { refreshToken })
              .then((res) => res.data)
              .finally(() => {
                refreshPromise = null;
              });
          }
          const refreshed = await refreshPromise;
          if (refreshed?.token) {
            localStorage.setItem('authToken', refreshed.token);
            if (refreshed.refreshToken) {
              localStorage.setItem('refreshToken', refreshed.refreshToken);
            }
            originalRequest.headers.Authorization = `Bearer ${refreshed.token}`;
            return apiClient(originalRequest);
          }
        } catch {
          localStorage.removeItem('authToken');
          localStorage.removeItem('refreshToken');
        }
      }
    }

    if (error.response) {
      const formattedError = {
        status: error.response.status,
        code: error.response.data?.code,
        issues: error.response.data?.issues || [],
        message: error.response.data?.message || 'Something went wrong',
        data: error.response.data,
      };
      return Promise.reject(formattedError);
    }

    return Promise.reject({
      status: 0,
      message: 'Network error. Please check your connection.',
    });
  }
);

// ==================== AUTH APIs ====================
export const signIn = (credentials) => apiClient.post(ENDPOINTS.AUTH.SIGNIN, credentials);
export const register = (userData) => apiClient.post(ENDPOINTS.AUTH.REGISTER, userData);
export const verifyOTP = (otpData) => apiClient.post(ENDPOINTS.AUTH.VERIFY_CONFIRM, { code: otpData.code });
export const resendOTP = () => apiClient.post(ENDPOINTS.AUTH.VERIFY_REQUEST, {});

// ==================== FLIGHTS APIs ====================
export const searchFlights = (payload) => apiClient.post(ENDPOINTS.FLIGHTS.SEARCH, payload);
export const revalidateFlightOffer = (reference) =>
  apiClient.post(ENDPOINTS.FLIGHTS.REVALIDATE(reference));
export const priceFlightBooking = (offerReference) =>
  apiClient.post(ENDPOINTS.FLIGHTS.PRICE, { offerReference });
export const createFlightBooking = (payload, idempotencyKey) =>
  apiClient.post(ENDPOINTS.FLIGHTS.BOOK, payload, {
    headers: { 'Idempotency-Key': idempotencyKey },
  });

// ==================== HOTELS APIs ====================
export const searchHotels = (payload) => apiClient.post(ENDPOINTS.HOTELS.SEARCH, payload);

// ==================== BOOKINGS & TRAVELERS APIs ====================
export const listBookings = (before) =>
  apiClient.get(ENDPOINTS.BOOKINGS.LIST, {
    params: before !== undefined && before !== null ? { before } : undefined,
  });
export const getBookingDetails = (bookingId) =>
  apiClient.get(ENDPOINTS.BOOKINGS.DETAILS(bookingId));
export const reconcileBooking = (bookingId) =>
  apiClient.post(ENDPOINTS.BOOKINGS.RECONCILE(bookingId));
export const getCancellationQuote = (bookingId) =>
  apiClient.post(ENDPOINTS.BOOKINGS.CANCEL_QUOTE(bookingId));
export const cancelBooking = (bookingId, payload) =>
  apiClient.post(ENDPOINTS.BOOKINGS.CANCEL(bookingId), payload);
export const createTraveler = (payload) =>
  apiClient.post(ENDPOINTS.TRAVELERS.CREATE, payload);
export const listTravelers = () =>
  apiClient.get(ENDPOINTS.TRAVELERS.LIST);

// ==================== ASK LAYLA APIs ====================
export const createAskLaylaConversation = () =>
  apiClient.post(ENDPOINTS.ASK_LAYLA.CONVERSATIONS);
export const sendAskLaylaMessage = (conversationId, text) =>
  apiClient.post(ENDPOINTS.ASK_LAYLA.MESSAGES(conversationId), { text }, { timeout: 240000 });

// ==================== USER APIs ====================
export const getUserProfile = () => apiClient.get(ENDPOINTS.USER.PROFILE);
export const updateUserProfile = (data) => apiClient.put(ENDPOINTS.USER.PROFILE, data);

export default apiClient;

export const listLaylaChats = () => apiClient.get(ENDPOINTS.ASK_LAYLA.CONVERSATIONS);
export const readLaylaChat = (id) => apiClient.get(ENDPOINTS.ASK_LAYLA.MESSAGES(id));
