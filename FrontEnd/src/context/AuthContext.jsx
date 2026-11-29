import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/authService';

/**
 * Authentication Context
 * Provides global state for user session and authentication tokens.
 */
const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [token, setToken] = useState(() => authService.getToken());
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    // Check if token exists on initial load
    const storedToken = authService.getToken();
    if (storedToken) {
      setToken(storedToken);
      // In production, fetch user profile with storedToken:
      // getUserProfile().then(setUser).catch(logout);
    }
    setIsLoading(false);
  }, []);

  const login = (newToken, userData = null) => {
    authService.setToken(newToken);
    setToken(newToken);
    if (userData) setUser(userData);
  };

  const logout = () => {
    authService.logout();
    setToken(null);
    setUser(null);
  };

  const value = {
    token,
    user,
    isAuthenticated: Boolean(token),
    isLoading,
    login,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export default AuthContext;
