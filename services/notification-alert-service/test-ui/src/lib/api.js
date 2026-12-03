import { useCallback } from 'react';
import { useSessions } from './session.jsx';
import { useLog } from './log.jsx';

export class ApiError extends Error {
  constructor(status, data) {
    super(data?.message || data?.error || (status ? `HTTP ${status}` : 'Network error: is the service running?'));
    this.status = status;
    this.data = data;
  }

  get fieldErrors() {
    return this.data?.validationErrors || {};
  }
}

/**
 * request(role, method, path, body?, { background }) -> parsed JSON (or null for 204).
 * Every call is written to the request log; background polling is flagged so the log can hide it.
 */
export function useApi() {
  const { getToken } = useSessions();
  const { add } = useLog();

  return useCallback(async (role, method, path, body, options = {}) => {
    const token = await getToken(role);
    if (!token) {
      throw new ApiError(401, { message: `Sign in as ${role} first (top bar).` });
    }
    const started = performance.now();
    let status = 0;
    let data = null;
    try {
      const response = await fetch(path, {
        method,
        headers: {
          Authorization: `Bearer ${token}`,
          ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        },
        body: body !== undefined ? JSON.stringify(body) : undefined,
      });
      status = response.status;
      const text = await response.text();
      if (text) {
        try {
          data = JSON.parse(text);
        } catch {
          data = text.trimStart().startsWith('<')
            ? {
                message: `Got an HTML page instead of JSON (HTTP ${status}): the API gateway is not answering on `
                  + ':8080, or another program uses that port (e.g. Oracle XE listener).',
              }
            : { message: text.slice(0, 500) };
        }
      }
      if ((status === 502 || status === 504) && !data?.error) {
        data = { message: `HTTP ${status}: the gateway or the service behind it is not reachable.` };
      }
      if (!response.ok) {
        if (status === 401 && !data) data = { message: 'Unauthorized: the token was refused.' };
        if (status === 403 && !data) data = { message: 'Forbidden: this role is not allowed here.' };
        throw new ApiError(status, data);
      }
      return data;
    } catch (error) {
      if (error instanceof ApiError) throw error;
      throw new ApiError(0, { message: `Network error: ${error.message}. Is the service running?` });
    } finally {
      add({
        id: crypto.randomUUID(),
        at: new Date().toISOString(),
        role,
        method,
        url: path,
        status,
        ms: Math.round(performance.now() - started),
        requestBody: body,
        responseBody: data,
        background: Boolean(options.background),
      });
    }
  }, [getToken, add]);
}
