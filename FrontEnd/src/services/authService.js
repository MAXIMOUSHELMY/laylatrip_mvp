import apiClient from './api';
import { ENDPOINTS } from './endpoints';

/**
 * AuthService
 * Handles authentication requests: login, registration, OTP, and social tokens.
 */
export const authService = {
  /**
   * Request sign in OTP
   * @param {{ email: string, phone: string, rememberDevice?: boolean }} credentials
   */
  signIn(credentials) {
    return apiClient.post(ENDPOINTS.AUTH.SIGNIN, credentials);
  },

  /**
   * Register a new user account
   * @param {{ firstName: string, lastName: string, email: string, password: string, phoneCountryCode?: string, phoneNumber?: string }} userData
   * @param {string} [verificationCode]
   */
  register(userData, verificationCode) {
    const config = verificationCode
      ? { headers: { 'X-Verification-Code': verificationCode } }
      : undefined;
    return apiClient.post(ENDPOINTS.AUTH.REGISTER, userData, config);
  },

  /**
   * Verify one-time passcode
   * @param {{ email: string, code: string, type?: string }} otpData
   */
  verifyOTP(otpData) {
    return apiClient.post(ENDPOINTS.AUTH.VERIFY_OTP, otpData);
  },

  /**
   * Resend one-time passcode
   * @param {{ email: string, type?: string }} data
   */
  resendOTP(data) {
    return apiClient.post(ENDPOINTS.AUTH.RESEND_OTP, data);
  },

  /**
   * Authenticate via third-party provider (Google/Apple)
   * @param {{ provider: 'google' | 'apple', token: string }} data
   */
  socialLogin(data) {
    return apiClient.post(ENDPOINTS.AUTH.SOCIAL, data);
  },

  /**
   * Save user authentication token in local storage
   */
  setToken(token) {
    localStorage.setItem('authToken', token);
  },

  /**
   * Retrieve current authentication token
   */
  getToken() {
    return localStorage.getItem('authToken');
  },

  /**
   * Remove authentication token
   */
  logout() {
    localStorage.removeItem('authToken');
  },
};

export default authService;
