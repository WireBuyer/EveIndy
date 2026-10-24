import { useEffect, useState, type ReactNode } from "react";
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

  async function logout() {
    if (isLoggingOut) return;
    setIsLoggingOut(true);

    try {
      const token = getXsrfToken();
      if (!token) throw new Error("Missing CSRF token");

      const response = await fetch("/api/logout", {
        method: "POST",
        credentials: "include",
        headers: { "X-XSRF-TOKEN": token },
      });
      if (response.ok) {
        setUser(null);
        await checkAuthStatus();
      } else {
        console.error(`Logout failed (${response.status})`);
      }
    } catch (error) {
      console.error(error);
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
