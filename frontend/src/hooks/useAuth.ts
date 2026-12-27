import { useAuthStore } from '@/stores/authStore';

export function useAuth() {
  const { user, token, isAuthenticated, isLoading, login, logout, setToken } = useAuthStore();
  return { user, token, isAuthenticated, isLoading, login, logout, setToken };
}
