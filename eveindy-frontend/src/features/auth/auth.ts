import { createContext, useContext } from "react";

export type AuthUser = {
  name: string;
  avatarUrl: string;
};

type AuthContextValue = {
  user: AuthUser | null;
  isLoggedIn: boolean;
  isLoading: boolean;
  isLoggingOut: boolean;
  checkAuthStatus: () => Promise<void>;
  logout: () => Promise<void>;
  getXsrfToken: () => string | undefined;
};

export const AuthContext = createContext<AuthContextValue | null>(null);

export async function getCurrentUser(): Promise<AuthUser | null> {
  try {
    const response = await fetch("/api/me", {
      credentials: "include",
      cache: "no-store",
    });
    if (response.ok) {
      return await response.json();
    } else {
      return null;
    }
  } catch (error) {
    console.error(error);
    return null;
  }
}

export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error("useAuth must be used within AuthProvider");
  return auth;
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
