import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { useAuthStore } from '@/stores/authStore';
import { toast } from 'react-hot-toast';
import type { ApiError } from '@/types';

// Keep browser requests on the frontend origin by default. Vite proxies /api
// to the gateway in development, avoiding cross-origin CORS failures. Set
// VITE_API_BASE when the deployed frontend and gateway use different origins.
const API_BASE = import.meta.env.VITE_API_BASE ?? '';

const api = axios.create({
  baseURL: API_BASE,
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = useAuthStore.getState().token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  async (error: AxiosError<ApiError>) => {
    const request = error.config;
    const method = request?.method?.toUpperCase() ?? 'REQUEST';
    const requestUrl = request ? api.getUri(request) : API_BASE;
    const status = error.response?.status ?? 0;
    const responseBody = error.response?.data as (ApiError & { error?: string }) | Record<string, unknown> | undefined;
    const serverMessage = typeof responseBody?.message === 'string'
      ? responseBody.message
      : typeof responseBody?.error === 'string'
        ? responseBody.error
        : responseBody && typeof responseBody === 'object'
          ? Object.entries(responseBody).map(([field, detail]) => `${field}: ${String(detail)}`).join(' · ')
          : undefined;
    const isClient = useAuthStore.getState().user?.roles.includes('CLIENT') ?? false;
    let message: string;

    if (error.response) {
      if (isClient && status >= 500) message = status === 503 && serverMessage
        ? `A banking service is temporarily unavailable. ${serverMessage}`
        : 'We can’t complete this right now. Please try again shortly.';
      else if (isClient && status === 403) message = serverMessage || 'You don’t have access to this service. Contact your bank if you think this is a mistake.';
      else if (isClient && status === 404) message = 'We couldn’t find that information. Please refresh and try again.';
      else if (isClient && status >= 400) message = `Please check the details and try again.${serverMessage ? ` ${serverMessage}` : ''}`;
      else message = `${method} ${requestUrl} failed with HTTP ${status}${serverMessage ? `: ${serverMessage}` : ''}`;
    } else if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      message = isClient ? 'This is taking longer than expected. Please try again.' : `Request timed out: ${method} ${requestUrl}. Check that the API is responding.`;
    } else if (error.request) {
      message = isClient ? 'We’re having trouble reaching your banking information. Please try again shortly.' : `No response from API: ${method} ${requestUrl}. Check that the backend gateway is running at ${API_BASE}. If it is running, check the browser console for a CORS error. (${error.code ?? error.message})`;
    } else {
      message = isClient ? 'We couldn’t complete that request. Please try again.' : `Could not send ${method} ${requestUrl}: ${error.message}`;
    }
    if (isClient) console.error('DigiBank request failed', { method, requestUrl, status, code: error.code, serverMessage });
    const apiError = Object.assign(new Error(message), {
      status,
      errors: error.response?.data?.errors,
    }) as Error & ApiError;

    if (status === 401) {
      const originalRequest = request as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
      if (originalRequest && !originalRequest._retry) {
        originalRequest._retry = true;
        try {
          const refreshedToken = await useAuthStore.getState().refreshSession();
          originalRequest.headers.Authorization = `Bearer ${refreshedToken}`;
          return api(originalRequest);
        } catch {
          useAuthStore.getState().logout();
          toast.error('Your sign-in expired. Please sign in again.');
        }
      } else {
        toast.error(isClient ? 'Your sign-in needs to be renewed. Please sign in again.' : `Access denied: ${method} ${requestUrl} returned HTTP 401.`);
      }
      if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }

    return Promise.reject(apiError);
  },
);

export { api };
export type { ApiError };
