import { createContext, useContext } from "react";
import { ApiError, apiFetch } from "../../lib/api";

export { getXsrfToken } from "../../lib/api";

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
    const response = await apiFetch("/api/me", { cache: "no-store" });
    return await response.json();
  } catch (error) {
    // 401 just means signed out
    if (!(error instanceof ApiError && error.status === 401)) {
      console.error(error);
    }
    return null;
  }
}

export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error("useAuth must be used within AuthProvider");
  return auth;
}
