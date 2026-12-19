import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { configureApiAuth } from '../services/apiClient';
import { authService } from '../services/authService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [accessToken, setAccessToken] = useState(null);
  const [initializing, setInitializing] = useState(true);
  const tokenRef = useRef(null);

  const applyAuthData = useCallback((authData) => {
    tokenRef.current = authData?.accessToken ?? null;
    setAccessToken(authData?.accessToken ?? null);
    setUser(authData?.user ?? null);
  }, []);

  const clearAuth = useCallback(() => {
    tokenRef.current = null;
    setAccessToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    configureApiAuth({
      getToken: () => tokenRef.current,
      setAuthData: applyAuthData,
      clearAuth,
    });
  }, [applyAuthData, clearAuth]);

  useEffect(() => {
    let mounted = true;
    const bootstrapSession = async () => {
      try {
        const authData = await authService.refresh();
        if (mounted && authData?.accessToken) {
          applyAuthData(authData);
        }
      } catch {
        if (mounted) {
          clearAuth();
        }
      } finally {
        if (mounted) {
          setInitializing(false);
        }
      }
    };
    bootstrapSession();
    return () => {
      mounted = false;
    };
  }, [applyAuthData, clearAuth]);

  const login = useCallback(
    async (credentials) => {
      const authData = await authService.login(credentials);
      applyAuthData(authData);
      return authData.user;
    },
    [applyAuthData]
  );

  const register = useCallback(
    async (payload) => {
      const authData = await authService.register(payload);
      applyAuthData(authData);
      return authData.user;
    },
    [applyAuthData]
  );

  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } finally {
      clearAuth();
    }
  }, [clearAuth]);

  const updateCurrentUser = useCallback((updatedUser) => {
    setUser(updatedUser);
  }, []);

  const value = {
    user,
    accessToken,
    initializing,
    isAuthenticated: Boolean(user && accessToken),
    login,
    register,
    logout,
    updateCurrentUser,
    hasRole: (roles) => {
      if (!user?.role) return false;
      return Array.isArray(roles) ? roles.includes(user.role) : user.role === roles;
    },
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
