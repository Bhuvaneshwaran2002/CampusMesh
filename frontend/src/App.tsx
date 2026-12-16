import { Settings } from "./Settings";
import { Navigate, Route, Routes } from "react-router-dom";
import { ProtectedLayout, RequireRole, ToastProvider } from "./components";
import {
  AccountsPage,
  AuditPage,
  BookingsPage,
  DashboardPage,
  LandingPage,
  LoginPage,
  NotFoundPage,
  NotificationsPage,
  RegisterPage,
  ReportsPage,
  RequestsPage,
  ResourcesPage,
  ResourceDetails,
} from "./pages";
import { useAuth } from "./hooks";

export default function App() {
  const { user } = useAuth();
  return (
    <ToastProvider>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<ProtectedLayout />}>
          <Route path="/app" element={<DashboardPage />} />
          <Route path="/app/settings" element={<Settings />} />
          <Route path="/app/resources/:id" element={<ResourceDetails />} />
          <Route path="/app/resources" element={<ResourcesPage />} />
          <Route path="/app/bookings" element={<BookingsPage />} />
          <Route path="/app/requests" element={<RequestsPage />} />
          <Route path="/app/notifications" element={<NotificationsPage />} />
          <Route
            path="/app/admin/accounts"
            element={
              <RequireRole roles={["ADMIN"]}>
                <AccountsPage />
              </RequireRole>
            }
          />
          <Route
            path="/app/admin/reports"
            element={
              <RequireRole roles={["ADMIN"]}>
                <ReportsPage />
              </RequireRole>
            }
          />
          <Route
            path="/app/admin/audit"
            element={
              <RequireRole roles={["ADMIN"]}>
                <AuditPage />
              </RequireRole>
            }
          />
        </Route>
        <Route
          path="/unauthorized"
          element={
            <main className="not-found">
              <span className="eyebrow">403 · ACCESS RESTRICTED</span>
              <h1>This area isn't available for your role.</h1>
              <p>Your account doesn't have permission to open this page.</p>
              <button
                className="button button-primary"
                onClick={() => window.location.assign("/app")}
              >
                Return to overview
              </button>
            </main>
          }
        />
        <Route path="*" element={<NotFoundPage />} />
        <Route
          path="/home"
          element={<Navigate to={user ? "/app" : "/"} replace />}
        />
      </Routes>
    </ToastProvider>
  );
}
