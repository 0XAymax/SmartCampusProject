import { getSession, signOut } from "next-auth/react";
import { refreshAccessToken } from "@/lib/auth/refreshAccessToken";

export const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8081";

// ─── Types ────────────────────────────────────────────────────────────────────

export class ApiError extends Error {
  public readonly userMessage: string;

  constructor(
    public readonly status: number,
    public readonly message: string,
    public readonly data?: unknown
  ) {
    super(message);
    this.name = "ApiError";
    this.userMessage = classifyError(this);
  }
}

export function classifyError(error: ApiError): string {
  if (error.status === 0) {
    return "Connection error, please check your internet";
  }

  if (error.status >= 500) {
    return "Something went wrong, please try again";
  }

  switch (error.status) {
    case 400:
    case 409:
    case 422:
      return error.message;
    case 403:
      return "You don't have permission to perform this action";
    case 404:
      return "The requested resource was not found";
    case 408:
      return "Request timed out, please try again";
    case 429:
      return "Too many requests, please slow down";
    default:
      return "An unexpected error occurred";
  }
}

type RequestOptions = Omit<RequestInit, "body"> & {
  body?: unknown;
  params?: Record<string, string | number | boolean | undefined>;
  /** How to read a successful response; errors are always JSON. Defaults to "json". */
  responseType?: "json" | "text";
};

// ─── Core client ─────────────────────────────────────────────────────────────

// ─── Core client ─────────────────────────────────────────────────────────────

async function request<T>(
  endpoint: string,
  options: RequestOptions = {}
): Promise<T> {
  const { body, params, headers, responseType = "json", ...rest } = options;

  // Build URL with query params
  const url = new URL(`${API_BASE_URL}${endpoint}`);
  if (params) {
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined) url.searchParams.set(key, String(value));
    });
  }

  // Attach current access token from the session
  const session = await getSession();
  const authHeaders: Record<string, string> = session?.accessToken
    ? { Authorization: `Bearer ${session.accessToken}` }
    : {};

  const makeRequest = (token: string | undefined) =>
    fetch(url.toString(), {
      ...rest,
      headers: {
        "Content-Type": "application/json",
        ...authHeaders,
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      ...(body !== undefined && { body: JSON.stringify(body) }),
    });

  let response: Response;

  try {
    response = await makeRequest(undefined);
  } catch {
    throw new ApiError(0, "Connection error, please check your internet");
  }

  // Handle 401: only attempt refresh if we had a valid authenticated session.
  // If there was no session or no accessToken, the 401 is expected — just throw.
  if (response.status === 401) {
    const hasSession = Boolean(session?.accessToken);

    if (!hasSession) {
      const data401 = await response.json().catch(() => null);
      throw new ApiError(
        401,
        data401?.message ?? "Request failed with status 401",
        data401
      );
    }

    const newToken = await refreshAccessToken();

    if (!newToken) {
      await signOut({ redirect: false });
      throw new ApiError(401, "Session expired. Please sign in again.");
    }

    try {
      response = await makeRequest(newToken);
    } catch {
      throw new ApiError(0, "Connection error, please check your internet");
    }

    // If still 401 after retry → sign out to avoid infinite loops
    if (response.status === 401) {
      await signOut({ redirect: false });
      throw new ApiError(401, "Session expired. Please sign in again.");
    }
  }

  // Handle no-content responses
  if (response.status === 204) {
    return undefined as T;
  }

  if (response.ok && responseType === "text") {
    return (await response.text()) as T;
  }

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    throw new ApiError(
      response.status,
      data?.message ?? `Request failed with status ${response.status}`,
      data
    );
  }

  return data as T;
}

// ─── HTTP helpers ─────────────────────────────────────────────────────────────

export const api = {
  get: <T>(endpoint: string, options?: RequestOptions) =>
    request<T>(endpoint, { ...options, method: "GET" }),

  post: <T>(endpoint: string, body?: unknown, options?: RequestOptions) =>
    request<T>(endpoint, { ...options, method: "POST", body }),

  put: <T>(endpoint: string, body?: unknown, options?: RequestOptions) =>
    request<T>(endpoint, { ...options, method: "PUT", body }),

  patch: <T>(endpoint: string, body?: unknown, options?: RequestOptions) =>
    request<T>(endpoint, { ...options, method: "PATCH", body }),

  delete: <T>(endpoint: string, options?: RequestOptions) =>
    request<T>(endpoint, { ...options, method: "DELETE" }),
};
