import axios, { AxiosError } from 'axios';
import type { ApiErrorBody } from '../types';
import { tokenStore } from './tokenStore';

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api';

export const apiClient = axios.create({
  baseURL,
  headers: { 'Content-Type': 'application/json' },
});

apiClient.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) {
    config.headers.set('Authorization', `******;
  }
  return config;
});

/** Event fired when the API returns 401 so the app can force a logout. */
export const UNAUTHORIZED_EVENT = 'tt:unauthorized';

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorBody>) => {
    if (error.response?.status === 401) {
      tokenStore.clear();
      window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
    }
    return Promise.reject(error);
  },
);

/** Extracts a human-readable message from an unknown error. */
export function getApiErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as ApiErrorBody | undefined;
    if (body?.message) {
      const details = body.details?.length ? `: ${body.details.join(', ')}` : '';
      return `${body.message}${details}`;
    }
    return error.message;
  }
  if (error instanceof Error) return error.message;
  return 'An unexpected error occurred';
}

/** Type guard that returns the parsed API error body when present. */
export function getApiErrorBody(error: unknown): ApiErrorBody | undefined {
  if (axios.isAxiosError(error)) {
    return error.response?.data as ApiErrorBody | undefined;
  }
  return undefined;
}
