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
        : typeof (responseBody as Record<string, unknown> | undefined)?.detail === 'string'
          ? String((responseBody as Record<string, unknown> | undefined)?.detail)
        : responseBody && typeof responseBody === 'object'
          ? Object.entries(responseBody).map(([field, detail]) => `${field}: ${String(detail)}`).join(' · ')
          : undefined;
    let message: string;

    if (error.response) {
      message = friendlyResponseMessage(status, serverMessage);
    } else if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      message = 'This is taking longer than expected. Please try again.';
    } else if (error.request) {
      message = 'We’re having trouble reaching the bank right now. Please try again shortly.';
    } else {
      message = 'We couldn’t complete that action. Please try again.';
    }
    console.error('DigiBank request failed', { method, requestUrl, status, code: error.code, serverMessage });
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
        toast.error('Your sign-in needs to be renewed. Please sign in again.');
      }
      if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }

    return Promise.reject(apiError);
  },
);

function friendlyResponseMessage(status: number, serverMessage?: string): string {
  const detail = serverMessage?.trim() ?? '';
  if (status === 400 || status === 422) {
    return 'Some information needs attention. Review the form and try again.';
  }
  if (status === 401) return 'Your sign-in has expired. Please sign in again.';
  if (status === 403) return 'You don’t have permission to do that. Contact your bank if you need access.';
  if (status === 404) return 'We couldn’t find that information. Refresh the page and try again.';
  if (status === 409) {
    const minimumBalance = detail.match(/below its minimum available balance of\s*([\d,.]+)\s*([A-Z]{3})/i);
    if (minimumBalance) {
      return `This debit would take the account below its required minimum balance of ${minimumBalance[1]} ${minimumBalance[2].toUpperCase()}. Enter a smaller amount and try again.`;
    }
    const dailyLimit = detail.match(/daily (?:account )?debit limit exceeded:\s*[\d,.]+\s*\/\s*([\d,.]+)\s*([A-Z]{3})?/i);
    if (dailyLimit) {
      return `This debit would exceed the daily limit of ${dailyLimit[1]}${dailyLimit[2] ? ` ${dailyLimit[2].toUpperCase()}` : ''}. Try a smaller amount.`;
    }
    return 'This action can’t be completed in the current account or request state. Refresh and try again.';
  }
  if (status === 503) return 'A banking service is temporarily unavailable. Please try again shortly.';
  if (status >= 500) return 'We couldn’t complete this right now. Please try again shortly.';
  return 'We couldn’t complete that action. Please try again.';
}

export { api };
export type { ApiError };
