import { createContext, useContext } from "react";
import { useQuery } from "@tanstack/react-query";
import { apiClient } from "./api";
import type { UserSession } from "./types";
interface AuthContextValue {
  user: UserSession | null;
  signIn(username: string, password: string): Promise<UserSession>;
  signOut(): void;
}
export const AuthContext = createContext<AuthContextValue | null>(null);
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within AuthProvider");
  return context;
}
export type ToastItem = {
  id: number;
  title: string;
  kind: "success" | "error";
};
export const ToastContext = createContext<
  (title: string, kind?: ToastItem["kind"]) => void
>(() => undefined);
export const useToast = () => useContext(ToastContext);
type Policy = {
  student_priority: number;
  faculty_priority: number;
  max_hours: number;
};
export function usePolicy() {
  return useQuery({
    queryKey: ["policy"],
    queryFn: async () => (await apiClient.get<Policy>("/scheduling")).data,
  });
}
export function formatDate(value?: string) {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(undefined, {
        dateStyle: "medium",
        timeStyle: "short",
      }).format(date);
}
