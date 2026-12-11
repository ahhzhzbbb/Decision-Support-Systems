export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  details?: string[];
}

export class ApiClientError extends Error {
  readonly status: number;
  readonly details: string[];

  constructor(message: string, status: number, details: string[] = []) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.details = details;
  }
}
