import type { ApiResponse, FieldErrorDetail } from "@/types/api";
import { clearAccessToken, getAccessToken } from "./token-storage";

const DEFAULT_API_BASE_URL = "http://localhost:8080/api/v1";

export const UNAUTHORIZED_EVENT = "portal:auth:unauthorized";

/**
 * Structured error thrown by {@link apiClient} when the backend returns a
 * non-2xx status or network failure.
 *
 * @author @Sonsiunhan
 */
export class ApiClientError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: readonly FieldErrorDetail[];

  constructor(
    status: number,
    code: string,
    message: string,
    fieldErrors: FieldErrorDetail[] = []
  ) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.code = code;
    this.fieldErrors = Object.freeze([...fieldErrors]);
  }

  getFieldError(field: string): string | undefined {
    return this.fieldErrors.find((item) => item.field === field)?.message;
  }
}

function getApiBaseUrl(): string {
  return (process.env.NEXT_PUBLIC_API_URL || DEFAULT_API_BASE_URL).replace(
    /\/+$/,
    ""
  );
}

function buildUrl(path: string): string {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return `${getApiBaseUrl()}${normalizedPath}`;
}

function notifyUnauthorized(): void {
  clearAccessToken();
  if (typeof window !== "undefined") {
    window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
  }
}

interface RequestOptions {
  method: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  formData?: FormData;
  headers?: Record<string, string>;
}

/**
 * Executes an HTTP request against the backend API, attaching the Bearer JWT
 * automatically and unwrapping the {@link ApiResponse} envelope.
 *
 * @author @Sonsiunhan
 */
async function request<T>(path: string, options: RequestOptions): Promise<T> {
  const headers: Record<string, string> = {
    Accept: "application/json",
    ...options.headers,
  };

  const token = getAccessToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let payload: BodyInit | undefined;
  if (options.formData) {
    payload = options.formData;
  } else if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
    payload = JSON.stringify(options.body);
  }

  let response: Response;
  try {
    response = await fetch(buildUrl(path), {
      method: options.method,
      headers,
      body: payload,
    });
  } catch {
    throw new ApiClientError(
      0,
      "NETWORK_ERROR",
      "Không thể kết nối đến máy chủ. Vui lòng thử lại sau."
    );
  }

  let parsed: ApiResponse<T> | null = null;
  try {
    parsed = (await response.json()) as ApiResponse<T>;
  } catch {
    parsed = null;
  }

  if (!response.ok || (parsed !== null && !parsed.success)) {
    const isLoginEndpoint = path === "/auth/login" || path === "auth/login";
    if (response.status === 401 && !isLoginEndpoint) {
      notifyUnauthorized();
    }

    throw new ApiClientError(
      response.status,
      parsed?.code ?? "HTTP_ERROR",
      parsed?.message ?? "Yêu cầu không thành công. Vui lòng thử lại.",
      parsed?.errors ?? []
    );
  }

  return (parsed?.data ?? undefined) as T;
}

export const apiClient = {
  get: <T>(path: string, headers?: Record<string, string>) =>
    request<T>(path, { method: "GET", headers }),
  post: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, { method: "POST", body, headers }),
  put: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, { method: "PUT", body, headers }),
  patch: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, { method: "PATCH", body, headers }),
  delete: <T>(path: string, headers?: Record<string, string>) =>
    request<T>(path, { method: "DELETE", headers }),
  upload: <T>(
    path: string,
    formData: FormData,
    headers?: Record<string, string>
  ) => request<T>(path, { method: "POST", formData, headers }),
};
