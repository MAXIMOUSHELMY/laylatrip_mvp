import apiClient from './api';
import { ENDPOINTS } from './endpoints';

const API_BASE = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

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
    return apiClient.post(ENDPOINTS.AUTH.VERIFY_REQUEST, {});
  },

  requestPasswordReset(email) { return apiClient.post(ENDPOINTS.AUTH.PASSWORD_RESET_REQUEST, { email }); },
  confirmPasswordReset(email, code, password) { return apiClient.post(ENDPOINTS.AUTH.PASSWORD_RESET_CONFIRM, { email, code, password }); },
  getProfile() {
    return apiClient.get(ENDPOINTS.USER.PROFILE);
  },

  async getGoogleOAuthUrl() {
    const redirectUri = `${window.location.origin}/oauth/callback?provider=google`;
    const rand = () => {
      const b = new Uint8Array(32);
      window.crypto.getRandomValues(b);
      return btoa(String.fromCharCode(...b)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
    };
    const verifier = rand(); const state = rand(); const nonce = rand();
    const digest = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
    const challenge = btoa(String.fromCharCode(...new Uint8Array(digest)))
      .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
    sessionStorage.setItem('googleOAuth', JSON.stringify({ verifier, state, nonce }));
    const params = new URLSearchParams({
      client_id: process.env.REACT_APP_GOOGLE_CLIENT_ID,
      redirect_uri: redirectUri,
      response_type: 'code',
      scope: 'openid email profile',
      prompt: 'select_account',
      state, nonce,
      code_challenge: challenge,
      code_challenge_method: 'S256',
    });
    return `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
  },

  getOAuthRedirectUrl(provider = 'google') {
    const redirectUri = `${window.location.origin}/oauth/callback?provider=${encodeURIComponent(provider)}`;
    const path = provider === 'apple' ? ENDPOINTS.AUTH.APPLE_OAUTH : ENDPOINTS.AUTH.GOOGLE_OAUTH;
    return `${API_BASE}${path}?redirect_uri=${encodeURIComponent(redirectUri)}`;
  },

  async checkOAuthBackendAvailable(provider = 'google') {
    try {
      const url = this.getOAuthRedirectUrl(provider);
      if (url.startsWith('https://accounts.google.com')) {
        return { available: true, url };
      }
      const res = await fetch(url, { method: 'HEAD', mode: 'cors' });
      return { available: res.ok || res.status === 302 || res.status === 405, url };
    } catch {
      return { available: false, url: this.getOAuthRedirectUrl(provider) };
    }
  },

  exchangeOAuthCode(provider, code, extra = {}) {
    const path =
      provider === 'apple' ? ENDPOINTS.AUTH.APPLE_CALLBACK : ENDPOINTS.AUTH.GOOGLE_CALLBACK;
    return apiClient.post(path, {
      code,
      redirectUri: `${window.location.origin}/oauth/callback?provider=${encodeURIComponent(provider)}`,
      ...extra,
    });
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
