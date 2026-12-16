import axios from "axios";
import type {
  ApiEnvelope,
  AuditEntry,
  Booking,
  Notification,
  Resource,
  ResourceRequest,
  UserSession,
  Utilization,
} from "./types";

const baseURL = import.meta.env.VITE_API_BASE_URL || "/api";
export const apiClient = axios.create({
  baseURL,
  // A sleeping Render web service can take about a minute to start.
  timeout: baseURL.startsWith("https://") ? 120_000 : 15_000,
  headers: { Accept: "application/json" },
});
apiClient.interceptors.request.use((config) => {
  const raw = sessionStorage.getItem("campusmesh.session");
  if (raw) {
    try {
      config.headers.Authorization = `Bearer ${(JSON.parse(raw) as UserSession).token}`;
    } catch {
      sessionStorage.removeItem("campusmesh.session");
    }
  }
  return config;
});
apiClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      error.config?.headers.Authorization &&
      error.config.headers.Authorization ===
        `Bearer ${JSON.parse(sessionStorage.getItem("campusmesh.session") ?? "null")?.token}`
    )
      window.dispatchEvent(new Event("campusmesh:unauthorized"));
    return Promise.reject(error);
  },
);

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    if (!error.response)
      return "CampusMesh could not reach the server. Check that the backend is running.";
    const data = error.response.data as
      { message?: string } | string | undefined;
    return typeof data === "object" && data?.message
      ? data.message
      : typeof data === "string" && data
        ? data
        : `Request failed (${error.response.status}).`;
  }
  return error instanceof Error
    ? error.message
    : "Something went wrong. Please try again.";
}

const form = (values: Record<string, string | number>) => {
  const body = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) =>
    body.set(key, String(value)),
  );
  return body;
};

export const api = {
  async login(username: string, password: string) {
    return (
      await apiClient.post<UserSession>(
        "/users/login",
        form({ username, password }),
      )
    ).data;
  },
  register(values: { username: string; password: string; fullName: string }) {
    return apiClient.post("/users", form(values));
  },
  createAccount(values: {
    username: string;
    password: string;
    fullName: string;
    role: string;
  }) {
    return apiClient.post("/users/admin-create", form(values));
  },
  async resources() {
    return (await apiClient.get<Resource[]>("/resources")).data;
  },
  createResource(values: Omit<Resource, "id" | "created_at">) {
    return apiClient.post("/resources", {
      ...values,
      ownerName: values.owner_name,
    });
  },
  updateResource(id: number, values: Omit<Resource, "id" | "created_at">) {
    return apiClient.put(`/resources/${id}`, {
      ...values,
      ownerName: values.owner_name,
    });
  },
  async bookings() {
    return (await apiClient.get<Booking[]>("/booking-requests")).data;
  },
  async createBooking(values: {
    resourceId: number;
    purpose: string;
    participantCount: number;
    startAt: string;
    endAt: string;
    priority: string;
  }) {
    return (await apiClient.post<string>("/booking-requests", form(values)))
      .data;
  },
  async setBookingStatus(id: number, status: string) {
    if (status === "REJECTED") {
      const reason = prompt("Reason for rejection");
      if (!reason?.trim()) throw Error("A reason is required");
      return (
        await apiClient.put(`/booking-requests/${id}/reject`, form({ reason }))
      ).data;
    }
    return (
      await apiClient.put(`/booking-requests/${id}/status`, null, {
        params: { status },
      })
    ).data;
  },
  async availability(
    resourceId: number,
    startAt: string,
    endAt: string,
    participantCount = 1,
  ) {
    return (
      await apiClient.get<
        ApiEnvelope<{ resourceId: number; available: boolean; reason?: string }>
      >("/booking-requests/availability", {
        params: { resourceId, startAt, endAt, participantCount },
      })
    ).data;
  },
  async alternatives(
    resourceId: number,
    startAt: string,
    endAt: string,
    participantCount = 1,
  ) {
    return (
      await apiClient.get<Resource[]>("/booking-requests/alternatives", {
        params: { resourceId, startAt, endAt, participantCount },
      })
    ).data;
  },
  async utilization() {
    return (await apiClient.get<Utilization[]>("/booking-requests/utilization"))
      .data;
  },
  async resourceRequests() {
    return (await apiClient.get<ResourceRequest[]>("/resource-requests")).data;
  },
  createResourceRequest(resourceId: number) {
    return apiClient.post("/resource-requests", null, {
      params: { resourceId },
    });
  },
  async setResourceRequestStatus(id: number, status: string) {
    return (
      await apiClient.put(`/resource-requests/${id}/status`, null, {
        params: { status },
      })
    ).data;
  },
  async notifications(userId: number) {
    const { data } = await apiClient.get<ApiEnvelope<Notification[]>>(
      `/notifications/${userId}`,
    );
    return data.data ?? [];
  },
  async markNotificationRead(id: number) {
    return (await apiClient.put(`/notifications/${id}/read`)).data;
  },
  async auditLogs() {
    return (await apiClient.get<AuditEntry[]>("/audit-logs")).data;
  },
};
