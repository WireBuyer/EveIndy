import { useEffect, useState, type ReactNode } from "react";
import {
  AuthContext,
  getCurrentUser,
  getXsrfToken,
  type AuthUser,
} from "./auth";

function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);

  async function checkAuthStatus() {
    setUser(await getCurrentUser());
  }

  useEffect(() => {
    getCurrentUser().then(setUser);
  }, []);

  async function logout() {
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
    }
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoggedIn: user !== null,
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
