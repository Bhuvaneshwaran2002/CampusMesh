import { ToastContext, type ToastItem } from "./hooks";
import { useQuery } from "@tanstack/react-query";
import { apiClient } from "./api";
import { useState, type ReactNode } from "react";
import { NavLink, Navigate, Outlet } from "react-router-dom";
import {
  Bell,
  CalendarDays,
  ChevronDown,
  ClipboardList,
  DoorOpen,
  FileBarChart,
  LayoutDashboard,
  LogOut,
  Menu,
  ShieldCheck,
  Users,
  X,
} from "lucide-react";
import { useAuth } from "./hooks";
import type { Role } from "./types";

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<ToastItem[]>([]);
  const toast = (title: string, kind: ToastItem["kind"] = "success") => {
    const id = Date.now() + Math.random();
    setItems((current) => [...current, { id, title, kind }]);
    window.setTimeout(
      () => setItems((current) => current.filter((item) => item.id !== id)),
      3800,
    );
  };
  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div className="toast-stack" aria-live="polite">
        {items.map((item) => (
          <div className={`toast toast-${item.kind}`} key={item.id}>
            {item.title}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function ProtectedLayout() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return (
    <AppShell>
      <Outlet />
    </AppShell>
  );
}

export function RequireRole({
  roles,
  children,
}: {
  roles: Role[];
  children: ReactNode;
}) {
  const { user } = useAuth();
  return user && roles.includes(user.role) ? (
    children
  ) : (
    <Navigate to="/app" replace />
  );
}

const navItems = [
  {
    to: "/app",
    label: "Overview",
    icon: LayoutDashboard,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/resources",
    label: "Resources",
    icon: DoorOpen,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/bookings",
    label: "Bookings",
    icon: CalendarDays,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/requests",
    label: "Resource requests",
    icon: ClipboardList,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/settings",
    label: "Profile",
    icon: Users,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/notifications",
    label: "Notifications",
    icon: Bell,
    roles: ["STUDENT", "FACULTY", "ADMIN"],
  },
  {
    to: "/app/admin/accounts",
    label: "Accounts",
    icon: Users,
    roles: ["ADMIN"],
  },
  {
    to: "/app/admin/reports",
    label: "Reports",
    icon: FileBarChart,
    roles: ["ADMIN"],
  },
  {
    to: "/app/admin/audit",
    label: "Audit log",
    icon: ShieldCheck,
    roles: ["ADMIN"],
  },
] as const;

function AppShell({ children }: { children: ReactNode }) {
  const { user, signOut } = useAuth();
  const [open, setOpen] = useState(false);
  const unread = useQuery({
    queryKey: ["notifications", "unread", user?.id],
    queryFn: async () => (await apiClient.get<number>("/me/unread")).data,
    refetchInterval: 15000,
  });
  const firstName = user?.full_name?.split(" ")[0] || user?.username;
  return (
    <div className="app-frame">
      <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
        <div className="brand-lockup">
          <CampusLogo />
          <button
            className="icon-button mobile-close"
            onClick={() => setOpen(false)}
            aria-label="Close navigation"
          >
            <X size={18} />
          </button>
        </div>
        <div className="workspace-label">WORKSPACE</div>
        <nav className="side-nav" aria-label="Main navigation">
          {navItems
            .filter(
              (item) =>
                user && (item.roles as readonly string[]).includes(user.role),
            )
            .map(({ to, label, icon: Icon }) => (
              <NavLink
                key={to}
                to={to}
                end={to === "/app"}
                onClick={() => setOpen(false)}
                className={({ isActive }) =>
                  `nav-link ${isActive ? "nav-link-active" : ""}`
                }
              >
                <Icon size={18} />
                <span>{label}</span>
                {label === "Notifications" && !!unread.data && (
                  <b className="ml-auto rounded-full bg-teal-700 px-2 text-white">
                    {unread.data}
                  </b>
                )}
              </NavLink>
            ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="support-card">
            <span className="support-icon">
              <ShieldCheck size={17} />
            </span>
            <strong>CampusMesh secure</strong>
            <p>Access is limited by your account role.</p>
          </div>
          <button className="signout-link" onClick={signOut}>
            <LogOut size={17} /> Sign out
          </button>
        </div>
      </aside>
      {open && (
        <button
          className="mobile-backdrop"
          aria-label="Close navigation"
          onClick={() => setOpen(false)}
        />
      )}
      <main className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              className="icon-button mobile-menu"
              onClick={() => setOpen(true)}
              aria-label="Open navigation"
            >
              <Menu size={20} />
            </button>
            <span className="breadcrumb">
              Campus workspace <span>/</span> {user?.role?.toLowerCase()}
            </span>
          </div>
          <NavLink to="/app/settings" className="topbar-user">
            <div className="user-copy">
              <strong>{firstName}</strong>
              <span>{user?.role?.toLowerCase()}</span>
            </div>
            <div className="avatar">{firstName?.slice(0, 1).toUpperCase()}</div>
            <ChevronDown size={14} className="muted-icon" />
          </NavLink>
        </header>
        <div className="page-wrap">{children}</div>
      </main>
    </div>
  );
}

export function PageHeader({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  action?: ReactNode;
}) {
  return (
    <div className="page-header">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {action && <div className="header-action">{action}</div>}
    </div>
  );
}
export function Panel({
  title,
  subtitle,
  action,
  children,
  className = "",
}: {
  title?: string;
  subtitle?: string;
  action?: ReactNode;
  children: ReactNode;
  className?: string;
}) {
  return (
    <section className={`panel ${className}`}>
      {(title || subtitle || action) && (
        <div className="panel-heading">
          <div>
            {title && <h2>{title}</h2>}
            {subtitle && <p>{subtitle}</p>}
          </div>
          {action}
        </div>
      )}
      {children}
    </section>
  );
}
export function StatusBadge({ status }: { status: string }) {
  const key = status.toLowerCase();
  return (
    <span className={`status status-${key}`}>
      {status.replaceAll("_", " ").toLowerCase()}
    </span>
  );
}
export function LoadingBlock({
  label = "Loading your campus data…",
}: {
  label?: string;
}) {
  return (
    <div className="loading-block">
      <span className="spinner" />
      {label}
    </div>
  );
}
export function ErrorBlock({
  message,
  retry,
}: {
  message: string;
  retry?: () => void;
}) {
  return (
    <div className="error-block">
      <strong>We couldn't load this section</strong>
      <p>{message}</p>
      {retry && (
        <button
          className="button button-secondary button-small"
          onClick={retry}
        >
          Try again
        </button>
      )}
    </div>
  );
}
export function EmptyBlock({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="empty-block">
      <span className="empty-icon">
        <ClipboardList size={22} />
      </span>
      <strong>{title}</strong>
      <p>{description}</p>
      {action}
    </div>
  );
}

export function CampusLogo() {
  return (
    <span className="campus-logo">
      <img src="/campusmesh.png" alt="CampusMesh" width="2720" height="1530" />
    </span>
  );
}
