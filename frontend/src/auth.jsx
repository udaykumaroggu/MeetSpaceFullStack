import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { request } from './api.js';
import { navigate } from './router.jsx';

const Auth = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(null);
  const [notice, setNotice] = useState('');
  const current = useRef(null);
  const logout = useCallback((message = '') => {
    current.current = null; setSession(null); setNotice(message); navigate('/login', true);
  }, []);
  const signIn = useCallback(async (email, password) => {
    const result = await request('/auth/login', { method: 'POST', body: { email: email.trim(), password } });
    const next = { token: result.accessToken, user: result.user, expiresAt: Date.now() + result.expiresIn * 1000 };
    current.current = next; setSession(next); setNotice('');
    return result.user;
  }, []);
  const register = useCallback((body) => request('/auth/register', { method: 'POST', body }), []);
  useEffect(() => {
    if (!session) return;
    const timeout = setTimeout(() => logout('Your session expired. Please sign in again.'), Math.max(0, session.expiresAt - Date.now()));
    return () => clearTimeout(timeout);
  }, [session, logout]);
  const api = useCallback(async (path, options = {}) => {
    const active = current.current;
    try { return await request(path, { ...options, token: active?.token }); }
    catch (error) {
      if (error.status === 401 && active && current.current === active) logout('Your session expired or is no longer valid. Sign in again.');
      throw error;
    }
  }, [logout]);
  // Access tokens stay in React memory, not localStorage/sessionStorage.
  return <Auth.Provider value={{ user: session?.user || null, signIn, register, logout, api, notice }}>{children}</Auth.Provider>;
}
export function useAuth() { return useContext(Auth); }
