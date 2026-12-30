export class ApiError extends Error {
  status: number;
  response: Response;

  constructor(response: Response) {
    super(`Request failed (${response.status} ${response.statusText}).`);
    this.name = "ApiError";
    this.status = response.status;
    this.response = response;
  }
}

let onUnauthorized: (() => void) | null = null;

// lets AuthProvider mark the user as logged out when any request gets a 401
export function setOnUnauthorized(listener: (() => void) | null) {
  onUnauthorized = listener;
}

export function getXsrfToken() {
  const cookie = document.cookie
    .split(";")
    .map((value) => value.trim())
    .find((value) => value.startsWith("XSRF-TOKEN="));
  return cookie
    ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length))
    : undefined;
}

export function isRequestCancelled(
  error: unknown,
  signal?: AbortSignal | null,
) {
  return (
    signal?.aborted === true ||
    (error instanceof Error && error.name === "AbortError")
  );
}

// throws ApiError on an HTTP error; callers decide how to log or show it
export async function apiFetch(
  url: string,
  init: RequestInit = {},
): Promise<Response> {
  const headers = new Headers(init.headers);
  const method = (init.method ?? "GET").toUpperCase();
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const token = getXsrfToken();
    if (token && !headers.has("X-XSRF-TOKEN")) {
      headers.set("X-XSRF-TOKEN", token);
    }
  }

  const response = await fetch(url, {
    credentials: "include",
    ...init,
    headers,
  });

  init.signal?.throwIfAborted();
  if (response.ok) return response;
  if (response.status === 401) onUnauthorized?.();
  throw new ApiError(response);
}
