import axios from 'axios';
import { ENDPOINTS } from './endpoints';

/**
 * Centralized Axios instance for LaylaTrip API.
 * Uses environment variable REACT_APP_API_URL or defaults to localhost:8080/api/v1.
 */
const BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api/v1';

const apiClient = axios.create({
  baseURL: BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

// Request interceptor: attach bearer token if available in storage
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

// Response interceptor: unify error structure
apiClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response) {
      // Server returned a response outside 2xx
      const formattedError = {
        status: error.response.status,
        message: error.response.data?.message || 'Something went wrong',
        data: error.response.data,
      };
      return Promise.reject(formattedError);
    }
    // Network or other client-side error
    return Promise.reject({
      status: 0,
      message: 'Network error. Please check your connection.',
    });
  }
);

// ==================== AUTH APIs ====================
export const signIn = (credentials) => apiClient.post(ENDPOINTS.AUTH.SIGNIN, credentials);
export const register = (userData) => apiClient.post(ENDPOINTS.AUTH.REGISTER, userData);
export const verifyOTP = (otpData) => apiClient.post(ENDPOINTS.AUTH.VERIFY_OTP, otpData);
export const resendOTP = (data) => apiClient.post(ENDPOINTS.AUTH.RESEND_OTP, data);
export const socialLogin = (data) => apiClient.post(ENDPOINTS.AUTH.SOCIAL, data);

// ==================== FLIGHTS APIs ====================
export const searchFlights = (params) => apiClient.get(ENDPOINTS.FLIGHTS.SEARCH, { params });
export const getTrendingRoutes = () => apiClient.get(ENDPOINTS.FLIGHTS.TRENDING);

// ==================== DEALS APIs ====================
export const getDeals = (category = 'all') => apiClient.get(`${ENDPOINTS.DEALS.GET_ALL}?category=${category}`);

// ==================== DESTINATIONS APIs ====================
export const getPopularDestinations = () => apiClient.get(ENDPOINTS.DESTINATIONS.POPULAR);

// ==================== HOTELS APIs ====================
export const searchHotels = (params) => apiClient.get(ENDPOINTS.HOTELS.SEARCH, { params });

// ==================== USER APIs ====================
export const getUserProfile = () => apiClient.get(ENDPOINTS.USER.PROFILE);
export const updateUserProfile = (data) => apiClient.put(ENDPOINTS.USER.PROFILE, data);

export default apiClient;
