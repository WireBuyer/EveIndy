import { useEffect, useState, type ReactNode } from "react";
import { apiFetch, setOnUnauthorized } from "../../lib/api";
import {
  AuthContext,
  getCurrentUser,
  getXsrfToken,
  type AuthUser,
} from "./auth";

function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  async function checkAuthStatus() {
    setIsLoading(true);
    try {
      setUser(await getCurrentUser());
    } finally {
      setIsLoading(false);
    }
  }

  useEffect(() => {
    getCurrentUser()
      .then(setUser)
      .finally(() => setIsLoading(false));
  }, []);

  useEffect(() => {
    setOnUnauthorized(() => setUser(null));
    return () => setOnUnauthorized(null);
  }, []);

  async function logout() {
    if (isLoggingOut) return;
    setIsLoggingOut(true);

    try {
      await apiFetch("/api/logout", {
        method: "POST",
      });
      setUser(null);
      window.location.replace("/");
    } catch {
      // apiFetch logs failed requests and applies the redirect policy.
    } finally {
      setIsLoggingOut(false);
    }
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoggedIn: user !== null,
        isLoading,
        isLoggingOut,
        checkAuthStatus,
        logout,
        getXsrfToken,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export default AuthProvider;
