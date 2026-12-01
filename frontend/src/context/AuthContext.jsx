import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  clearAuthSession,
  getAuthSession,
  onUnauthorized,
  setAuthSession,
  sstApi
} from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => getAuthSession());
  const [authNotice, setAuthNotice] = useState(null);

  const logout = useCallback((notice = null) => {
    clearAuthSession();
    setSession(null);
    setAuthNotice(typeof notice === 'string' ? notice : null);
  }, []);

  useEffect(() => {
    onUnauthorized(() => {
      logout('Sua sessão expirou ou o token foi rejeitado. Faça login novamente.');
    });
    return () => onUnauthorized(null);
  }, [logout]);

  const loginLocal = useCallback(async (usuario, senha) => {
    const authResponse = await sstApi.loginLocal(usuario, senha);
    setAuthSession(authResponse);
    setSession(authResponse);
    setAuthNotice(null);
    return authResponse;
  }, []);

  const loginOAuth2 = useCallback(async (code) => {
    const redirectUri = `${window.location.origin}/oauth2/callback`;
    const authResponse = await sstApi.loginOAuth2Callback({ code, redirectUri });
    setAuthSession(authResponse);
    setSession(authResponse);
    setAuthNotice(null);
    return authResponse;
  }, []);

  const value = {
    session,
    authNotice,
    isAuthenticated: Boolean(session?.accessToken),
    loginLocal,
    loginOAuth2,
    logout
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth deve ser utilizado dentro de AuthProvider');
  }
  return ctx;
}
