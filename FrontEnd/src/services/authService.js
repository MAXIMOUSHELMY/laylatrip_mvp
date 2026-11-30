import apiClient from './api';
import { ENDPOINTS } from './endpoints';

/**
 * AuthService
 * Handles authentication requests aligned with /api/auth/* and /api/account/verification/*.
 */
export const authService = {
  signIn(credentials) {
    return apiClient.post(ENDPOINTS.AUTH.SIGNIN, {
      email: credentials.email,
      password: credentials.password,
    });
  },

  register(userData) {
    return apiClient.post(ENDPOINTS.AUTH.REGISTER, {
      fullName: userData.fullName,
      email: userData.email,
      password: userData.password,
      ...(userData.phone ? { phone: userData.phone } : {}),
    });
  },

  verifyOTP(otpData) {
    return apiClient.post(ENDPOINTS.AUTH.VERIFY_CONFIRM, {
      code: otpData.code,
    });
  },

  resendOTP() {
    return apiClient.post(ENDPOINTS.AUTH.VERIFY_REQUEST);
  },

  getProfile() {
    return apiClient.get(ENDPOINTS.USER.PROFILE);
  },

  setToken(token, refreshToken) {
    if (token) localStorage.setItem('authToken', token);
    if (refreshToken) localStorage.setItem('refreshToken', refreshToken);
  },

  getToken() {
    return localStorage.getItem('authToken');
  },

  logout() {
    const token = localStorage.getItem('authToken');
    if (token) {
      apiClient.post(ENDPOINTS.AUTH.LOGOUT).catch(() => {});
    }
    localStorage.removeItem('authToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('userEmail');
    localStorage.removeItem('userFullName');
  },
};

export default authService;
