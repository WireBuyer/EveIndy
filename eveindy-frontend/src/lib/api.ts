const errorRedirects = {
  "/plans": "/plans/",
  "/structures": "/structures/",
};

export class ApiError extends Error {
  status: number;
  response: Response;
  redirected: boolean;

  constructor(response: Response, redirected: boolean) {
    super(`Request failed (${response.status} ${response.statusText}).`);
    this.name = "ApiError";
    this.status = response.status;
    this.response = response;
    this.redirected = redirected;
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

export async function apiFetch(
  url: string,
  init: RequestInit = {},
  {
    redirectOnHttpError = true,
    pagePath = window.location.pathname,
  }: { redirectOnHttpError?: boolean; pagePath?: string } = {},
): Promise<Response> {
  const pathname = pagePath.replace(/\/+$/, "") || "/";
  const redirectPath = Object.entries(errorRedirects).find(
    ([prefix]) => pathname === prefix || pathname.startsWith(`${prefix}/`),
  )?.[1];
  const canRedirect =
    redirectOnHttpError &&
    redirectPath !== undefined &&
    pathname !== redirectPath.replace(/\/+$/, "");
  const headers = new Headers(init.headers);
  const method = (init.method ?? "GET").toUpperCase();
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const token = getXsrfToken();
    if (token && !headers.has("X-XSRF-TOKEN")) {
      headers.set("X-XSRF-TOKEN", token);
    }
  }

  let response: Response;
  try {
    response = await fetch(url, { credentials: "include", ...init, headers });
  } catch (error) {
    if (!isRequestCancelled(error, init.signal)) {
      console.error(error);
      if (canRedirect) window.location.replace(redirectPath);
    }
    throw error;
  }

  init.signal?.throwIfAborted();
  if (response.ok) return response;
  if (response.status === 401) onUnauthorized?.();

  // 503 means ESI data is still loading; the page shows a message instead of redirecting
  const redirected = canRedirect && ![400, 409, 503].includes(response.status);
  const error = new ApiError(response, redirected);
  console.error(error);
  if (redirected) window.location.replace(redirectPath);
  throw error;
}
