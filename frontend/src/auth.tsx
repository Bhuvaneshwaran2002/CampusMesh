import { AuthContext } from "./hooks";
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { api, apiClient } from "./api";
import type { UserSession } from "./types";

function readSession(): UserSession | null {
  try {
    const raw = sessionStorage.getItem("campusmesh.session");
    if (!raw) return null;
    const value = JSON.parse(raw) as UserSession;
    return value.token && value.username && value.role ? value : null;
  } catch {
    sessionStorage.removeItem("campusmesh.session");
    return null;
  }
}
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserSession | null>(readSession);
  const queryClient = useQueryClient();
  useEffect(() => {
    const expire = () => {
      sessionStorage.removeItem("campusmesh.session");
      queryClient.clear();
      setUser(null);
    };
    window.addEventListener("campusmesh:unauthorized", expire);
    return () => window.removeEventListener("campusmesh:unauthorized", expire);
  }, [queryClient]);
  const value = useMemo<NonNullable<React.ContextType<typeof AuthContext>>>(
    () => ({
      user,
      async signIn(username, password) {
        const session = await api.login(username, password);
        queryClient.clear();
        sessionStorage.setItem("campusmesh.session", JSON.stringify(session));
        setUser(session);
        return session;
      },
      signOut() {
        const token = user?.token;
        if (token)
          void apiClient
            .post("/me/logout", null, {
              headers: { Authorization: "Bearer " + token },
            })
            .catch(() => undefined);
        sessionStorage.removeItem("campusmesh.session");
        queryClient.clear();
        setUser(null);
      },
    }),
    [queryClient, user],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
