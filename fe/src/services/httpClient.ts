import { APP_CONFIG } from '../config/app.config';
import { MESSAGES } from '../constants/messages';
import { ApiClientError, type ApiErrorResponse } from '../types/api.types';

type QueryValue = string | number | boolean | number[] | string[] | null | undefined;
type QueryParams = Record<string, QueryValue>;

function buildUrl(path: string, query?: QueryParams): string {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  const base = APP_CONFIG.apiBaseUrl;
  let fullPath: string;
  if (!base) {
    fullPath = normalizedPath;
  } else if (base.endsWith('/api') && normalizedPath.startsWith('/api/')) {
    fullPath = `${base}${normalizedPath.slice(4)}`;
  } else {
    fullPath = `${base}${normalizedPath}`;
  }

  const isAbsolute = /^https?:\/\//i.test(fullPath);
  const url = isAbsolute
    ? new URL(fullPath)
    : new URL(fullPath, window.location.origin);

  if (query) {
    for (const [key, value] of Object.entries(query)) {
      if (value === undefined || value === null || value === '') {
        continue;
      }
      if (Array.isArray(value)) {
        if (value.length > 0) {
          url.searchParams.set(key, value.join(','));
        }
      } else {
        url.searchParams.set(key, String(value));
      }
    }
  }
  return isAbsolute ? url.toString() : `${url.pathname}${url.search}`;
}

async function parseError(response: Response): Promise<ApiClientError> {
  try {
    const data = (await response.json()) as Partial<ApiErrorResponse>;
    const message = data.message || response.statusText || MESSAGES.loadError;
    const details = Array.isArray(data.details) ? data.details : [];
    return new ApiClientError(message, response.status, details);
  } catch {
    return new ApiClientError(response.statusText || MESSAGES.loadError, response.status);
  }
}

export function extractErrorMessage(error: unknown): { message: string; details: string[] } {
  if (error instanceof ApiClientError) {
    return { message: error.message, details: error.details };
  }
  if (error instanceof Error) {
    return { message: error.message || MESSAGES.loadError, details: [] };
  }
  return { message: MESSAGES.loadError, details: [] };
}

export async function requestJson<T>(
  path: string,
  options: {
    method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
    query?: QueryParams;
    body?: unknown;
    signal?: AbortSignal;
  } = {},
): Promise<T> {
  const { method = 'GET', query, body, signal } = options;
  const headers: Record<string, string> = {
    Accept: 'application/json',
  };
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal,
    });
  } catch {
    throw new ApiClientError(MESSAGES.loadError, 0);
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export async function downloadBlob(
  path: string,
  fallbackFilename: string,
  query?: QueryParams,
): Promise<void> {
  let response: Response;
  try {
    response = await fetch(buildUrl(path, query), { method: 'GET' });
  } catch {
    throw new ApiClientError(MESSAGES.actionError, 0);
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  const blob = await response.blob();
  const disposition = response.headers.get('Content-Disposition');
  let filename = fallbackFilename;
  if (disposition) {
    const match = /filename="?([^"]+)"?/i.exec(disposition);
    if (match?.[1]) {
      filename = match[1];
    }
  }

  const blobUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(blobUrl);
}
