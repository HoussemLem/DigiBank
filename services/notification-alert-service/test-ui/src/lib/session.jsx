import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { DEMO_USERS } from './constants.js';
import { useLog } from './log.jsx';

const TOKEN_URL = '/realms/digibank/protocol/openid-connect/token';
const CLIENT_ID = 'digibank-frontend';
const STORAGE_KEY = 'digibank-test-console.sessions';
const SessionContext = createContext(null);

export function decodeJwt(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(payload).split('').map((c) => `%${c.charCodeAt(0).toString(16).padStart(2, '0')}`).join(''),
    );
    return JSON.parse(json);
  } catch {
    return {};
  }
}

function toSession(tokenResponse) {
  const claims = decodeJwt(tokenResponse.access_token);
  const now = Date.now();
  return {
    accessToken: tokenResponse.access_token,
    refreshToken: tokenResponse.refresh_token,
    expiresAt: now + tokenResponse.expires_in * 1000,
    refreshExpiresAt: now + (tokenResponse.refresh_expires_in || 1800) * 1000,
    userId: claims.sub,
    username: claims.preferred_username,
    email: claims.email,
    name: [claims.given_name, claims.family_name].filter(Boolean).join(' '),
    roles: claims.realm_access?.roles?.filter((r) => ['CLIENT', 'BANK_AGENT', 'ADMINISTRATOR'].includes(r)) || [],
  };
}

async function tokenRequest(params) {
  const response = await fetch(TOKEN_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ client_id: CLIENT_ID, ...params }),
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(data.error_description || data.error || `Keycloak answered ${response.status}`);
    error.status = response.status;
    throw error;
  }
  return data;
}

function loadStored() {
  try {
    return JSON.parse(sessionStorage.getItem(STORAGE_KEY)) || {};
  } catch {
    return {};
  }
}

/**
 * One Keycloak session per demo role (client, agent, admin), refreshed automatically
 * with the refresh token, so the 5-minute access token never expires during a demo.
 */
export function SessionProvider({ children }) {
  const [sessions, setSessions] = useState(loadStored);
  const sessionsRef = useRef(sessions);
  const refreshing = useRef({});
  const { add: addLog } = useLog();

  useEffect(() => {
    sessionsRef.current = sessions;
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(sessions));
  }, [sessions]);

  const setRole = useCallback((role, session) => {
    setSessions((current) => {
      const next = { ...current };
      if (session) next[role] = session;
      else delete next[role];
      sessionsRef.current = next;
      return next;
    });
  }, []);

  const login = useCallback(async (role, username, password) => {
    const started = performance.now();
    try {
      const session = toSession(await tokenRequest({ grant_type: 'password', username, password }));
      setRole(role, session);
      addLog({
        id: crypto.randomUUID(), at: new Date().toISOString(), role, method: 'POST', url: TOKEN_URL,
        status: 200, ms: Math.round(performance.now() - started), requestBody: { grant_type: 'password', username },
        responseBody: { sub: session.userId, username: session.username, roles: session.roles, expires_in: '…' },
      });
      return session;
    } catch (error) {
      addLog({
        id: crypto.randomUUID(), at: new Date().toISOString(), role, method: 'POST', url: TOKEN_URL,
        status: error.status || 0, ms: Math.round(performance.now() - started),
        requestBody: { grant_type: 'password', username }, responseBody: { error: error.message },
      });
      throw error;
    }
  }, [addLog, setRole]);

  /** Demo convention from the README: password = username. */
  const loginAllDemo = useCallback(async () => {
    const results = await Promise.allSettled(
      Object.values(DEMO_USERS).map((u) => login(u.role, u.username, u.username)),
    );
    const failed = results.filter((r) => r.status === 'rejected');
    if (failed.length) throw failed[0].reason;
  }, [login]);

  const logout = useCallback((role) => setRole(role, null), [setRole]);

  /** Returns a valid access token, refreshing it 30 s before it expires. */
  const getToken = useCallback(async (role) => {
    const session = sessionsRef.current[role];
    if (!session) return null;
    if (session.expiresAt - 30_000 > Date.now()) return session.accessToken;
    if (session.refreshExpiresAt < Date.now()) {
      setRole(role, null);
      return null;
    }
    if (!refreshing.current[role]) {
      refreshing.current[role] = tokenRequest({ grant_type: 'refresh_token', refresh_token: session.refreshToken })
        .then((data) => {
          const refreshed = toSession(data);
          setRole(role, refreshed);
          return refreshed.accessToken;
        })
        .catch(() => {
          setRole(role, null);
          return null;
        })
        .finally(() => {
          delete refreshing.current[role];
        });
    }
    return refreshing.current[role];
  }, [setRole]);

  const value = useMemo(
    () => ({ sessions, login, loginAllDemo, logout, getToken }),
    [sessions, login, loginAllDemo, logout, getToken],
  );
  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSessions() {
  return useContext(SessionContext);
}
