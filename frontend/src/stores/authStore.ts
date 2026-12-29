import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';
import type { AuthState, User, UserRole } from '@/types';

const KEYCLOAK_ISSUER = import.meta.env.VITE_KEYCLOAK_ISSUER ?? 'http://localhost:8180/realms/digibank';
const KEYCLOAK_CLIENT_ID = import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'digibank-frontend';
const ROLE_NAMES: UserRole[] = ['CLIENT', 'BANK_AGENT', 'ADMINISTRATOR'];

type JwtPayload = {
  sub?: string;
  userId?: string | number;
  exp?: number;
  preferred_username?: string;
  email?: string;
  given_name?: string;
  family_name?: string;
  realm_access?: { roles?: string[] };
};

type KeycloakTokenResponse = { access_token?: string; refresh_token?: string; error_description?: string };

function parseJwt(token: string): JwtPayload {
  try {
    const base64Url = token.split('.')[1];
    if (!base64Url) return {};
    const normalized = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(atob(normalized).split('').map((char) => `%${(`00${char.charCodeAt(0).toString(16)}`).slice(-2)}`).join(''));
    return JSON.parse(json) as JwtPayload;
  } catch {
    return {};
  }
}

function isExpired(token: string | null) {
  if (!token) return true;
  const { exp } = parseJwt(token);
  return !exp || exp * 1000 <= Date.now() + 10_000;
}

function userFromToken(token: string): User {
  const payload = parseJwt(token);
  const roles = (payload.realm_access?.roles ?? []).filter((role): role is UserRole => ROLE_NAMES.includes(role as UserRole));
  const username = payload.preferred_username ?? payload.sub ?? 'DigiBank user';
  const idClaim = Number(payload.userId);
  const usernameSuffix = username.match(/(\d+)$/)?.[1];
  return {
    id: payload.sub ?? '',
    bankId: Number.isFinite(idClaim) && idClaim > 0 ? idClaim : (usernameSuffix ? Number(usernameSuffix) : undefined),
    username,
    email: payload.email,
    firstName: payload.given_name,
    lastName: payload.family_name,
    roles,
  };
}

async function tokenRequest(body: URLSearchParams): Promise<KeycloakTokenResponse> {
  try {
    const response = await fetch(`${KEYCLOAK_ISSUER}/protocol/openid-connect/token`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body,
    });
    const data = await response.json().catch(() => ({})) as KeycloakTokenResponse;
    if (!response.ok) {
      const reason = data.error_description?.toLowerCase() ?? '';
      if (reason.includes('invalid user credentials')) throw new Error('That identifier or password doesn’t match. Check your details and try again.');
      throw new Error('We couldn’t sign you in right now. Check your details or try again shortly.');
    }
    if (!data.access_token) throw new Error('Sign-in couldn’t be completed. Please try again.');
    return data;
  } catch (error) {
    if (error instanceof Error && (
      error.message.startsWith('That identifier')
      || error.message.startsWith('We couldn’t sign you in')
      || error.message.startsWith('Sign-in couldn’t')
    )) throw error;
    throw new Error('We’re having trouble reaching sign-in right now. Please try again shortly.');
  }
}

let refreshInFlight: Promise<string> | null = null;

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      user: null,
      token: null,
      refreshToken: null,
      isAuthenticated: false,
      isLoading: true,

      setToken: (token, refreshToken) => {
        const user = userFromToken(token);
        set({ token, refreshToken: refreshToken === undefined ? get().refreshToken : refreshToken, user, isAuthenticated: true, isLoading: false });
      },

      login: async (username, password) => {
        const body = new URLSearchParams({ client_id: KEYCLOAK_CLIENT_ID, grant_type: 'password', username, password, scope: 'openid profile email roles' });
        const data = await tokenRequest(body);
        get().setToken(data.access_token!, data.refresh_token ?? null);
      },

      refreshSession: async () => {
        if (refreshInFlight) return refreshInFlight;
        const currentRefreshToken = get().refreshToken;
        if (!currentRefreshToken) throw new Error('Your sign-in has expired. Please sign in again.');
        const body = new URLSearchParams({ client_id: KEYCLOAK_CLIENT_ID, grant_type: 'refresh_token', refresh_token: currentRefreshToken });
        refreshInFlight = tokenRequest(body).then((data) => {
          get().setToken(data.access_token!, data.refresh_token ?? currentRefreshToken);
          return data.access_token!;
        }).finally(() => { refreshInFlight = null; });
        return refreshInFlight;
      },

      restoreSession: async () => {
        const { token, refreshToken } = get();
        if (!token) {
          set({ isLoading: false, isAuthenticated: false, user: null });
          return;
        }
        try {
          if (isExpired(token)) {
            if (!refreshToken) throw new Error('Session expired');
            await get().refreshSession();
          } else {
            set({ user: userFromToken(token), isAuthenticated: true, isLoading: false });
          }
        } catch {
          get().logout();
        }
      },

      logout: () => {
        refreshInFlight = null;
        set({ user: null, token: null, refreshToken: null, isAuthenticated: false, isLoading: false });
        if (typeof window !== 'undefined') window.localStorage.removeItem('auth-storage');
      },
    }),
    {
      name: 'auth-storage',
      storage: createJSONStorage(() => localStorage),
      partialize: (state) => ({ token: state.token, refreshToken: state.refreshToken, user: state.user, isAuthenticated: state.isAuthenticated }),
      onRehydrateStorage: () => (state) => { void state?.restoreSession(); },
    },
  ),
);

export function hasRole(user: User | null, role: UserRole) { return user?.roles.includes(role) ?? false; }
export function hasAnyRole(user: User | null, roles: UserRole[]) { return user?.roles.some((role) => roles.includes(role)) ?? false; }
