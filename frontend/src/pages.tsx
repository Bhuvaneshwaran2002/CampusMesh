import { formatDate, useToast, usePolicy } from "./hooks";
import { Analytics, Pager, Priority } from "./Operations";
import { useParams, useSearchParams } from "react-router-dom";
import { Directory, Schedule } from "./Settings";
import { useMemo, useState, type FormEvent, type ReactNode } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Activity,
  ArrowRight,
  Bell,
  CalendarClock,
  CalendarDays,
  Check,
  CheckCircle2,
  CircleAlert,
  Clock3,
  Download,
  DoorOpen,
  Filter,
  Plus,
  Search,
  ShieldCheck,
  Sparkles,
  Users,
  X,
} from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { api, apiClient, errorMessage } from "./api";
import { useAuth } from "./hooks";
import {
  EmptyBlock,
  ErrorBlock,
  LoadingBlock,
  PageHeader,
  Panel,
  StatusBadge,
  CampusLogo,
} from "./components";
import type { AuditEntry, Booking, Resource } from "./types";

function Metric({
  label,
  value,
  hint,
  icon: Icon,
  tone = "navy",
}: {
  label: string;
  value: number | string;
  hint: string;
  icon: typeof Activity;
  tone?: string;
}) {
  return (
    <div className="metric-card">
      <div className={`metric-icon tone-${tone}`}>
        <Icon size={19} />
      </div>
      <div className="metric-label">{label}</div>
      <div className="metric-value">{value}</div>
      <div className="metric-hint">{hint}</div>
    </div>
  );
}
function csvDownload(name: string, rows: object[]) {
  if (!rows.length) return false;
  const columns = Object.keys(rows[0]);
  const escape = (value: unknown) =>
    `"${String(value ?? "")
      .replace(/^(?=\s*[=+@-])/, "'")
      .replaceAll('"', '""')}"`;
  const content = [
    columns.map(escape).join(","),
    ...rows.map((row) =>
      columns
        .map((column) => escape((row as Record<string, unknown>)[column]))
        .join(","),
    ),
  ].join("\r\n");
  const url = URL.createObjectURL(
    new Blob([content], { type: "text/csv;charset=utf-8" }),
  );
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = name;
  anchor.click();
  URL.revokeObjectURL(url);
  return true;
}

export function LandingPage() {
  const { user } = useAuth();
  if (user) return <Navigate to="/app" replace />;
  return (
    <div className="landing-page">
      <header className="landing-nav">
        <Link to="/" className="brand-lockup landing-brand">
          <CampusLogo />
        </Link>
        <div className="landing-links">
          <a href="#how-it-works">How it works</a>
          <Link to="/login">Sign in</Link>
          <Link className="button button-primary button-small" to="/register">
            Create student account <ArrowRight size={15} />
          </Link>
        </div>
      </header>
      <section className="hero-section">
        <div className="hero-copy">
          <div className="hero-kicker">
            <span className="kicker-dot" /> CAMPUS RESOURCE BOOKING
          </div>
          <h1>
            Make room for
            <br />
            <span>great ideas.</span>
          </h1>
          <p>
            Find the right campus space, see when it's free, and request a
            booking without the back-and-forth.
          </p>
          <div className="hero-actions">
            <Link className="button button-primary" to="/register">
              Get started <ArrowRight size={16} />
            </Link>
            <Link className="button button-ghost" to="/login">
              Sign in to CampusMesh
            </Link>
          </div>
          <div className="hero-note">
            <ShieldCheck size={15} /> Institution-managed access for students,
            faculty, and administrators
          </div>
        </div>
        <div className="hero-art" aria-hidden="true">
          <div className="hero-grid" />
          <div className="hero-orbit orbit-one" />
          <div className="hero-orbit orbit-two" />
          <div className="floating-card card-booking">
            <div className="floating-icon">
              <DoorOpen size={17} />
            </div>
            <div>
              <strong>Studio 04</strong>
              <span>Available · 2:00 PM</span>
            </div>
            <span className="availability-dot" />
          </div>
          <div className="floating-card card-calendar">
            <div className="calendar-top">
              <span>THIS WEEK</span>
              <CalendarDays size={16} />
            </div>
            <div className="calendar-days">
              <span>
                M<br />
                <b>12</b>
              </span>
              <span>
                T<br />
                <b>13</b>
              </span>
              <span className="selected-day">
                W<br />
                <b>14</b>
              </span>
              <span>
                T<br />
                <b>15</b>
              </span>
              <span>
                F<br />
                <b>16</b>
              </span>
            </div>
            <div className="calendar-slot">
              <span />
              Seminar room · 10:30 AM
            </div>
          </div>
          <div className="floating-card card-conflict">
            <span className="conflict-mark">
              <Check size={14} />
            </span>
            <span>
              <strong>Schedule confirmed</strong>
              <small>No booking conflicts</small>
            </span>
          </div>
        </div>
      </section>
      <section className="landing-features" id="how-it-works">
        <div className="section-intro">
          <span className="eyebrow">HOW IT WORKS</span>
          <h2>
            Campus resources,
            <br />
            made easier to share.
          </h2>
        </div>
        <div className="feature-grid">
          <Feature
            icon={<Search size={19} />}
            title="Find the right fit"
            body="Browse resources by category and see the details before you make a request."
          />
          <Feature
            icon={<CalendarClock size={19} />}
            title="Book with clarity"
            body="Check a time window before submitting. Active overlapping requests are detected."
          />
          <Feature
            icon={<Sparkles size={19} />}
            title="See alternatives"
            body="When a resource is busy, find another available resource for the same time."
          />
        </div>
      </section>
      <footer className="landing-footer">
        <Link to="/" className="footer-brand">
          <CampusLogo />
        </Link>
        <span>College spaces, coordinated.</span>
        <Link to="/login">
          Sign in <ArrowRight size={14} />
        </Link>
      </footer>
    </div>
  );
}
function Feature({
  icon,
  title,
  body,
}: {
  icon: ReactNode;
  title: string;
  body: string;
}) {
  return (
    <div className="feature-card">
      <span className="feature-icon">{icon}</span>
      <h3>{title}</h3>
      <p>{body}</p>
    </div>
  );
}

export function LoginPage() {
  const { user, signIn } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/app" replace />;
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    setBusy(true);
    setError("");
    try {
      await signIn(String(data.get("username")), String(data.get("password")));
      navigate("/app", { replace: true });
    } catch (failure) {
      setError(errorMessage(failure));
    } finally {
      setBusy(false);
    }
  }
  return (
    <AuthFrame
      label="WELCOME BACK"
      title="Sign in to your campus."
      description="Use the account provided or approved by your institution."
    >
      <form className="form-stack" onSubmit={submit}>
        <Field label="Username">
          <input
            name="username"
            autoComplete="username"
            required
            placeholder="e.g. jordan.lee"
          />
        </Field>
        <Field label="Password">
          <input
            name="password"
            type="password"
            autoComplete="current-password"
            required
            placeholder="Enter your password"
          />
        </Field>
        {error && (
          <div className="inline-error" role="alert">
            <CircleAlert size={16} />
            {error}
          </div>
        )}
        <button className="button button-primary button-full" disabled={busy}>
          {busy ? "Signing in…" : "Sign in"}
          <ArrowRight size={16} />
        </button>
      </form>
      <div className="auth-bottom">
        New to CampusMesh? <Link to="/register">Create a Student account</Link>
      </div>
    </AuthFrame>
  );
}
export function RegisterPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const toast = useToast();
  if (user) return <Navigate to="/app" replace />;
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    if (String(data.get("password")) !== String(data.get("confirm"))) {
      setError("The passwords do not match.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await api.register({
        username: String(data.get("username")).trim(),
        password: String(data.get("password")),
        fullName: String(data.get("fullName")).trim(),
      });
      toast("Student account created. You can sign in now.");
      navigate("/login");
    } catch (failure) {
      setError(errorMessage(failure));
    } finally {
      setBusy(false);
    }
  }
  return (
    <AuthFrame
      label="STUDENT REGISTRATION"
      title="Start with your campus account."
      description="Public registration creates a Student account. Faculty access is provisioned by an administrator."
    >
      <form className="form-stack" onSubmit={submit}>
        <Field label="Full name">
          <input
            name="fullName"
            autoComplete="name"
            minLength={2}
            maxLength={150}
            required
          />
        </Field>
        <Field label="Username">
          <input
            name="username"
            autoComplete="username"
            minLength={3}
            maxLength={100}
            required
          />
        </Field>
        <Field label="Password">
          <input
            name="password"
            type="password"
            autoComplete="new-password"
            minLength={12}
            required
          />
          <small>Use at least 12 characters.</small>
        </Field>
        <Field label="Confirm password">
          <input
            name="confirm"
            type="password"
            autoComplete="new-password"
            minLength={12}
            required
          />
        </Field>
        {error && (
          <div className="inline-error" role="alert">
            <CircleAlert size={16} />
            {error}
          </div>
        )}
        <button className="button button-primary button-full" disabled={busy}>
          {busy ? "Creating account…" : "Create Student account"}
          <ArrowRight size={16} />
        </button>
      </form>
      <div className="auth-bottom">
        Already registered? <Link to="/login">Sign in</Link>
      </div>
    </AuthFrame>
  );
}
function AuthFrame({
  label,
  title,
  description,
  children,
}: {
  label: string;
  title: string;
  description: string;
  children: ReactNode;
}) {
  return (
    <div className="auth-screen">
      <div className="auth-side">
        <Link to="/" className="brand-lockup">
          <CampusLogo />
        </Link>
        <div className="auth-side-copy">
          <span className="eyebrow">THE CAMPUS, IN SYNC</span>
          <h2>
            Good spaces make
            <br />
            good work happen.
          </h2>
          <p>
            Find, request, and coordinate shared campus resources from one
            place.
          </p>
        </div>
        <span className="auth-side-foot">
          A calmer way to share what we have.
        </span>
      </div>
      <div className="auth-form-side">
        <div className="auth-form-wrap">
          <Link to="/" className="mobile-brand">
            <CampusLogo />
          </Link>
          <span className="eyebrow">{label}</span>
          <h1>{title}</h1>
          <p className="auth-description">{description}</p>
          {children}
        </div>
      </div>
    </div>
  );
}
function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
    </label>
  );
}

export function DashboardPage() {
  const { user } = useAuth();
  const resources = useQuery({
    queryKey: ["resources"],
    queryFn: api.resources,
  });
  const bookings = useQuery({ queryKey: ["bookings"], queryFn: api.bookings });
  const requests = useQuery({
    queryKey: ["resource-requests"],
    queryFn: api.resourceRequests,
  });
  const utilization = useQuery({
    queryKey: ["utilization"],
    queryFn: api.utilization,
    enabled: user?.role === "ADMIN",
  });
  const rows = bookings.data ?? [];
  const pending = rows.filter((row) => row.status === "PENDING").length;
  const upcoming = rows
    .filter(
      (row) =>
        ["PENDING", "APPROVED", "CONFIRMED"].includes(row.status) &&
        new Date(row.start_at).getTime() >= Date.now(),
    )
    .sort((a, b) => a.start_at.localeCompare(b.start_at));
  const confirmed = rows.filter((row) => row.status === "CONFIRMED").length;
  const displayName =
    user?.full_name?.split(" ")[0] || user?.username || "there";
  return (
    <>
      <PageHeader
        eyebrow={`${new Intl.DateTimeFormat(undefined, { weekday: "long", month: "long", day: "numeric" }).format(new Date())} · ${user?.role.toLowerCase()}`}
        title={`Good to see you, ${displayName}.`}
        description={
          user?.role === "ADMIN"
            ? "Your campus resource activity, in one view."
            : user?.role === "FACULTY"
              ? "Plan teaching sessions and review your academic requests."
              : "Here’s what’s happening with your campus plans."
        }
        action={
          <Link className="button button-primary" to="/app/bookings">
            <Plus size={16} /> Request a booking
          </Link>
        }
      />
      {(resources.isLoading || bookings.isLoading) && <LoadingBlock />}
      {(resources.isError || bookings.isError) && (
        <ErrorBlock message={errorMessage(resources.error ?? bookings.error)} />
      )}
      {resources.data && bookings.data && (
        <>
          <div className="metric-grid">
            <Metric
              label="Campus resources"
              value={resources.data.length}
              hint="Available in the directory"
              icon={DoorOpen}
              tone="navy"
            />
            <Metric
              label={
                user?.role === "ADMIN"
                  ? "All booking requests"
                  : "Your booking requests"
              }
              value={rows.length}
              hint={`${pending} awaiting a decision`}
              icon={CalendarDays}
              tone="teal"
            />
            <Metric
              label="Confirmed bookings"
              value={confirmed}
              hint="Across the visible schedule"
              icon={CheckCircle2}
              tone="green"
            />
            <Metric
              label="Resource requests"
              value={requests.data?.length ?? 0}
              hint="In your request list"
              icon={CalendarClock}
              tone="gold"
            />
          </div>
          <div className="dashboard-grid">
            <Panel
              title="Your upcoming schedule"
              subtitle={
                user?.role === "ADMIN"
                  ? "Upcoming active bookings across campus"
                  : "Upcoming bookings on your account"
              }
              action={
                <Link className="text-link" to="/app/bookings">
                  View bookings <ArrowRight size={14} />
                </Link>
              }
            >
              {upcoming.length === 0 ? (
                <EmptyBlock
                  title="No upcoming bookings"
                  description="When you request a space, its status and time will appear here."
                  action={
                    <Link
                      className="button button-secondary button-small"
                      to="/app/resources"
                    >
                      Browse resources
                    </Link>
                  }
                />
              ) : (
                <div className="schedule-list">
                  {upcoming.slice(0, 5).map((booking) => (
                    <div className="schedule-row" key={booking.id}>
                      <div className="schedule-date">
                        <strong>{new Date(booking.start_at).getDate()}</strong>
                        <span>
                          {new Intl.DateTimeFormat(undefined, {
                            month: "short",
                          }).format(new Date(booking.start_at))}
                        </span>
                      </div>
                      <div className="schedule-main">
                        <strong>
                          {resourceTitle(resources.data, booking.resource_id)}
                        </strong>
                        <span>
                          {booking.purpose} · {formatDate(booking.start_at)}
                        </span>
                      </div>
                      <StatusBadge status={booking.status} />
                    </div>
                  ))}
                </div>
              )}
            </Panel>
            <Panel
              title="At a glance"
              subtitle="Your account and current workload"
            >
              <div className="profile-card">
                <div className="profile-avatar">
                  {user?.full_name?.slice(0, 1).toUpperCase()}
                </div>
                <div>
                  <strong>{user?.full_name}</strong>
                  <span>@{user?.username}</span>
                </div>
                <StatusBadge status={user?.role ?? "STUDENT"} />
              </div>
              <div className="quick-stats">
                <div>
                  <span>Open requests</span>
                  <strong>{pending}</strong>
                </div>
                <div>
                  <span>Upcoming</span>
                  <strong>{upcoming.length}</strong>
                </div>
              </div>
              <Link className="text-link full-link" to="/app/notifications">
                Check notifications <ArrowRight size={14} />
              </Link>
            </Panel>
          </div>
          {user?.role === "ADMIN" && (
            <>
              <Analytics />
              <div className="dashboard-grid admin-analytics">
                <Panel
                  title="Resource utilization"
                  subtitle="Confirmed booking count by resource"
                  action={
                    <Link className="text-link" to="/app/admin/reports">
                      Open reports <ArrowRight size={14} />
                    </Link>
                  }
                >
                  {utilization.isLoading ? (
                    <LoadingBlock />
                  ) : utilization.isError ? (
                    <ErrorBlock message={errorMessage(utilization.error)} />
                  ) : utilization.data?.length ? (
                    <UtilizationChart rows={utilization.data.slice(0, 8)} />
                  ) : (
                    <EmptyBlock
                      title="No confirmed activity yet"
                      description="Utilization appears here when bookings become confirmed."
                    />
                  )}
                </Panel>
                <Panel
                  title="Pending approvals"
                  subtitle="Requests waiting for Admin review"
                  className="pending-panel"
                >
                  <div className="pending-number">
                    {pending}
                    <span>requests</span>
                  </div>
                  <p>
                    Review pending requests and make a decision from the
                    bookings workspace.
                  </p>
                  <Link
                    className="button button-secondary button-small"
                    to="/app/bookings?status=PENDING"
                  >
                    Review queue <ArrowRight size={14} />
                  </Link>
                </Panel>
              </div>
            </>
          )}
        </>
      )}
    </>
  );
}

function UtilizationChart({
  rows,
}: {
  rows: { resource_title: string; confirmed_booking_count: number }[];
}) {
  return (
    <div className="chart-wrap">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart
          data={rows}
          margin={{ top: 8, right: 8, bottom: 4, left: -20 }}
        >
          <CartesianGrid
            strokeDasharray="3 3"
            vertical={false}
            stroke="#e9eef3"
          />
          <XAxis
            dataKey="resource_title"
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#748296", fontSize: 11 }}
          />
          <YAxis
            allowDecimals={false}
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#748296", fontSize: 11 }}
          />
          <Tooltip cursor={{ fill: "#f3f8f8" }} />
          <Bar
            dataKey="confirmed_booking_count"
            name="Confirmed bookings"
            fill="#2563df"
            radius={[5, 5, 0, 0]}
            maxBarSize={46}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
function resourceTitle(resources: Resource[], id: number) {
  return (
    resources.find((resource) => resource.id === id)?.title ?? `Resource #${id}`
  );
}

export function ResourcesPage() {
  const { user } = useAuth();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("all");
  const [editing, setEditing] = useState<Resource | null>(null);
  const [dialog, setDialog] = useState(false);
  const resources = useQuery({
    queryKey: ["resources"],
    queryFn: api.resources,
  });
  const save = useMutation({
    mutationFn: (payload: {
      id?: number;
      values: Omit<Resource, "id" | "created_at">;
    }) =>
      payload.id
        ? api.updateResource(payload.id, payload.values)
        : api.createResource(payload.values),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["resources"] });
      void queryClient.invalidateQueries({ queryKey: ["resource"] });
      setDialog(false);
      setEditing(null);
      toast(editing ? "Resource updated." : "Resource added to the directory.");
    },
    onError: (error) => toast(errorMessage(error), "error"),
  });
  const request = useMutation({
    mutationFn: api.createResourceRequest,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["resource-requests"] });
      toast("Your resource request was submitted.");
    },
    onError: (error) => toast(errorMessage(error), "error"),
  });
  const categories = [
    ...new Set((resources.data ?? []).map((resource) => resource.category)),
  ].sort();
  const filtered = useMemo(
    () =>
      (resources.data ?? []).filter(
        (resource) =>
          `${resource.title} ${resource.category} ${resource.owner_name} ${resource.description ?? ""}`
            .toLowerCase()
            .includes(search.toLowerCase()) &&
          (category === "all" || resource.category === category),
      ),
    [resources.data, search, category],
  );
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    save.mutate({
      id: editing?.id,
      values: {
        maintenanceFrom: String(data.get("maintenanceFrom")) || null,
        maintenanceUntil: String(data.get("maintenanceUntil")) || null,
        location: String(data.get("location")),
        capacity: Number(data.get("capacity")) || null,
        opens: String(data.get("opens")) || null,
        closes: String(data.get("closes")) || null,
        active: data.has("active"),
        maintenance: data.has("maintenance"),
        title: String(data.get("title")).trim(),
        category: String(data.get("category")).trim(),
        owner_name: String(data.get("owner")).trim(),
        description: String(data.get("description")).trim() || null,
      },
    });
  }
  return (
    <>
      <PageHeader
        eyebrow="CAMPUS DIRECTORY"
        title="Resources"
        description="Browse spaces and shared equipment listed by your campus."
        action={
          user?.role === "ADMIN" && (
            <button
              className="button button-primary"
              onClick={() => {
                setEditing(null);
                setDialog(true);
              }}
            >
              <Plus size={16} /> Add resource
            </button>
          )
        }
      />
      <Panel
        title="Resource directory"
        subtitle={`${resources.data?.length ?? 0} listed resources`}
      >
        <div className="toolbar">
          <label className="search-field">
            <Search size={16} />
            <input
              value={search}
              onChange={(event) => {
                setPage(0);
                setSearch(event.target.value);
              }}
              placeholder="Search by name, category, or owner"
              aria-label="Search resources"
            />
          </label>
          <label className="select-field">
            <Filter size={15} />
            <select
              value={category}
              onChange={(event) => {
                setPage(0);
                setCategory(event.target.value);
              }}
              aria-label="Filter by category"
            >
              <option value="all">All categories</option>
              {categories.map((item) => (
                <option key={item}>{item}</option>
              ))}
            </select>
          </label>
        </div>
        {resources.isLoading ? (
          <LoadingBlock />
        ) : resources.isError ? (
          <ErrorBlock
            message={errorMessage(resources.error)}
            retry={() => void resources.refetch()}
          />
        ) : filtered.length === 0 ? (
          <EmptyBlock
            title="No resources match"
            description="Try another search or category filter."
          />
        ) : (
          <div className="resource-grid">
            {filtered.slice(page * 9, page * 9 + 9).map((resource) => (
              <ResourceCard
                key={resource.id}
                resource={resource}
                isAdmin={user?.role === "ADMIN"}
                onRequest={() => request.mutate(resource.id)}
                requesting={request.isPending}
                onEdit={() => {
                  setEditing(resource);
                  setDialog(true);
                }}
              />
            ))}
          </div>
        )}
        <Pager page={page} total={filtered.length} change={setPage} />
      </Panel>
      {dialog && (
        <dialog
          className="modal-card"
          ref={(element) => {
            if (element && !element.open) element.showModal();
          }}
          onCancel={() => setDialog(false)}
          aria-modal="true"
          aria-labelledby="resource-dialog-title"
        >
          <div className="modal-heading">
            <div>
              <span className="eyebrow">RESOURCE MANAGEMENT</span>
              <h2 id="resource-dialog-title">
                {editing ? "Update resource" : "Add a resource"}
              </h2>
            </div>
            <button
              className="icon-button"
              onClick={() => setDialog(false)}
              aria-label="Close"
            >
              <X size={18} />
            </button>
          </div>
          <form className="form-stack" onSubmit={submit}>
            <Field label="Resource name">
              <input
                name="title"
                autoFocus
                required
                maxLength={150}
                defaultValue={editing?.title}
              />
            </Field>
            <div className="form-row">
              <Field label="Category">
                <input
                  name="category"
                  required
                  maxLength={50}
                  defaultValue={editing?.category}
                  placeholder="Classroom, lab…"
                />
              </Field>
              <Field label="Owner / department">
                <input
                  name="owner"
                  required
                  maxLength={100}
                  defaultValue={editing?.owner_name}
                />
              </Field>
            </div>
            <Field label="Location">
              <input
                name="location"
                maxLength={150}
                defaultValue={editing?.location}
              />
            </Field>
            <Field label="Capacity">
              <input
                type="number"
                name="capacity"
                min="1"
                defaultValue={editing?.capacity ?? ""}
              />
            </Field>
            <div className="form-row">
              <Field label="Opens">
                <input
                  type="time"
                  name="opens"
                  defaultValue={editing?.opens?.slice(0, 5)}
                />
              </Field>
              <Field label="Closes">
                <input
                  type="time"
                  name="closes"
                  defaultValue={
                    editing?.closes?.startsWith("24")
                      ? ""
                      : editing?.closes?.slice(0, 5)
                  }
                />
              </Field>
            </div>
            <label>
              <input
                type="checkbox"
                name="active"
                defaultChecked={editing?.active ?? true}
              />{" "}
              Active
            </label>
            <label>
              <input
                type="checkbox"
                name="maintenance"
                defaultChecked={editing?.maintenance}
              />{" "}
              Under maintenance
            </label>
            <div className="form-row">
              <Field label="Maintenance from">
                <input
                  name="maintenanceFrom"
                  type="datetime-local"
                  defaultValue={editing?.maintenance_from ?? ""}
                />
              </Field>
              <Field label="Maintenance until">
                <input
                  name="maintenanceUntil"
                  type="datetime-local"
                  defaultValue={editing?.maintenance_until ?? ""}
                />
              </Field>
            </div>
            <Field label="Description">
              <textarea
                name="description"
                maxLength={4000}
                rows={3}
                defaultValue={editing?.description ?? ""}
              />
            </Field>
            <div className="form-actions">
              <button
                type="button"
                className="button button-secondary"
                onClick={() => setDialog(false)}
              >
                Cancel
              </button>
              <button
                className="button button-primary"
                disabled={save.isPending}
              >
                {save.isPending
                  ? "Saving…"
                  : editing
                    ? "Save changes"
                    : "Add resource"}
              </button>
            </div>
          </form>
        </dialog>
      )}
    </>
  );
}
function ResourceCard({
  resource,
  isAdmin,
  requesting,
  onRequest,
  onEdit,
}: {
  resource: Resource;
  isAdmin: boolean;
  requesting: boolean;
  onRequest(): void;
  onEdit(): void;
}) {
  return (
    <article className="resource-card">
      <div className="resource-card-top">
        <span className="resource-glyph">
          <DoorOpen size={19} />
        </span>
        <span className="category-pill">{resource.category}</span>
      </div>
      <h3>
        <Link className="hover:underline" to={"/app/resources/" + resource.id}>
          {resource.title}
        </Link>
      </h3>
      <small>
        {resource.location} / {resource.capacity ?? "No set limit"} /{" "}
        {resource.active === false
          ? "Inactive"
          : resource.maintenance
            ? "Maintenance"
            : resource.opens?.slice(0, 5) +
              " - " +
              resource.closes?.slice(0, 5)}
      </small>
      {resource.maintenance_from && (
        <small>
          Maintenance {formatDate(resource.maintenance_from)} to{" "}
          {formatDate(resource.maintenance_until)}
        </small>
      )}
      <p className="resource-description">
        {resource.description || "No description has been added."}
      </p>
      <div className="resource-meta">
        <Users size={15} />
        <span>{resource.owner_name}</span>
      </div>
      <div className="resource-card-actions">
        {resource.active && !resource.maintenance && (
          <Link
            className="button button-primary button-small"
            to={"/app/bookings?resource=" + resource.id}
          >
            Book
          </Link>
        )}
        {isAdmin ? (
          <button
            className="button button-secondary button-small"
            onClick={onEdit}
          >
            Edit details
          </button>
        ) : (
          <button
            className="button button-secondary button-small"
            onClick={onRequest}
            disabled={
              requesting || resource.active === false || resource.maintenance
            }
          >
            Request access <ArrowRight size={14} />
          </button>
        )}
      </div>
    </article>
  );
}

export function ResourceDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const query = useQuery({
    queryKey: ["resource", id],
    queryFn: async () =>
      (await apiClient.get<Resource>("/resources/" + Number(id))).data,
  });
  if (query.isError) return <ErrorBlock message={errorMessage(query.error)} />;
  const r = query.data;
  if (!r) return <LoadingBlock />;
  return (
    <>
      <PageHeader
        eyebrow={r.category}
        title={r.title}
        description={[r.location, r.owner_name].filter(Boolean).join(" / ")}
        action={
          <Link className="text-link" to="/app/resources">
            Back to directory
          </Link>
        }
      />
      <Panel
        title={
          !r.active
            ? "Inactive"
            : r.maintenance
              ? "Under maintenance"
              : "Operating hours " +
                r.opens?.slice(0, 5) +
                " - " +
                r.closes?.slice(0, 5)
        }
        subtitle={"Capacity: " + (r.capacity ?? "No set limit")}
      >
        <p className="whitespace-pre-wrap break-words">{r.description}</p>
        {r.maintenance_from && (
          <p>
            Maintenance {formatDate(r.maintenance_from)} to{" "}
            {formatDate(r.maintenance_until)}
          </p>
        )}
      </Panel>
      {r.active && !r.maintenance && (
        <Schedule
          resourceId={r.id}
          choose={(day) =>
            navigate("/app/bookings?resource=" + r.id + "&day=" + day)
          }
        />
      )}
    </>
  );
}
export function BookingsPage() {
  const [params] = useSearchParams();
  const policy = usePolicy();
  const [filter, setFilter] = useState(params.get("status") ?? "");
  const [page, setPage] = useState(0);
  function choose(day: string) {
    const form = document.querySelector<HTMLFormElement>("#booking-form")!;
    for (const name of ["startAt", "endAt"]) {
      const field = form.elements.namedItem(name) as HTMLInputElement;
      field.value =
        day +
        "T" +
        (field.value.slice(11) || (name === "startAt" ? "09:00" : "10:00"));
    }
    setAvailability(null);
    form.scrollIntoView({ block: "center" });
  }
  const { user } = useAuth();
  const toast = useToast();
  const client = useQueryClient();
  const [slots, setSlots] = useState<{ start_at: string; end_at: string }[]>(
    [],
  );
  const [availability, setAvailability] = useState<{
    available: boolean;
    reason?: string;
    alternatives: Resource[];
  } | null>(null);
  const [checkError, setCheckError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);
  const resources = useQuery({
    queryKey: ["resources"],
    queryFn: api.resources,
  });
  const bookings = useQuery({ queryKey: ["bookings"], queryFn: api.bookings });
  const create = useMutation({
    mutationFn: api.createBooking,
    onSuccess: (message) => {
      setPage(0);
      void client.invalidateQueries();
      setAvailability(null);
      toast(
        typeof message === "string" &&
          message !== "Booking request created successfully!"
          ? message
          : "Booking request submitted.",
        message === "Booking request created successfully!"
          ? "success"
          : "error",
      );
    },
    onError: (error) => toast(errorMessage(error), "error"),
  });
  const status = useMutation({
    mutationFn: ({ id, value }: { id: number; value: string }) =>
      api.setBookingStatus(id, value),
    onSuccess: () => {
      setPage(0);
      void client.invalidateQueries();
      toast("Booking status updated.");
    },
    onError: (error) => toast(errorMessage(error), "error"),
    onSettled: () => setBusyId(null),
  });
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    setCheckError("");
    create.mutate(
      {
        resourceId: Number(data.get("resourceId")),
        purpose: String(data.get("purpose")).trim(),
        participantCount: Number(data.get("participants")),
        startAt: String(data.get("startAt")),
        endAt: String(data.get("endAt")),
        priority: String(data.get("priority")),
      },
      { onError: () => void check(form) },
    );
  }
  async function check(formElement: HTMLFormElement) {
    const data = new FormData(formElement);
    const id = Number(data.get("resourceId"));
    const start = String(data.get("startAt"));
    const end = String(data.get("endAt"));
    setCheckError("");
    setSlots([]);
    setAvailability(null);
    try {
      const result = await api.availability(
        id,
        start,
        end,
        Number(data.get("participants")),
      );
      if (!result.data.available) {
        const participantCount = Number(data.get("participants"));
        const alternatives = await api.alternatives(
          id,
          start,
          end,
          Number(data.get("participants")),
        );
        setSlots(
          (
            await apiClient.get("/booking-requests/slots", {
              params: {
                resourceId: id,
                startAt: start,
                endAt: end,
                participantCount,
              },
            })
          ).data,
        );
        setAvailability({
          available: false,
          reason: result.data.reason,
          alternatives,
        });
      } else setAvailability({ available: true, alternatives: [] });
    } catch (error) {
      setCheckError(errorMessage(error));
    }
  }
  const list = (bookings.data ?? [])
    .filter((b) => !filter || b.status === filter)
    .sort((a, b) => {
      const rank = ["LOW", "NORMAL", "HIGH", "ACADEMIC_HIGH"];
      return filter === "PENDING"
        ? rank.indexOf(b.priority) - rank.indexOf(a.priority) || a.id - b.id
        : b.id - a.id;
    });
  const admin = user?.role === "ADMIN";
  const canReview = admin;
  return (
    <>
      <PageHeader
        eyebrow="SCHEDULING"
        title="Bookings"
        description={
          admin
            ? "Review requests and coordinate the campus schedule."
            : "Request a resource and keep track of your bookings."
        }
      />
      <Schedule choose={choose} />
      <div className="booking-layout">
        <Panel
          title="Request a booking"
          subtitle={
            policy.data
              ? "Campus local time / " +
                policy.data.max_hours +
                " hours maximum"
              : "Check the time window before submitting."
          }
        >
          <form
            id="booking-form"
            className="form-stack"
            onSubmit={submit}
            onChange={() => {
              setCheckError("");
              setAvailability(null);
            }}
            onReset={() => setAvailability(null)}
          >
            <Field label="Resource">
              <select
                key={resources.data?.length}
                name="resourceId"
                required
                defaultValue={params.get("resource") ?? ""}
              >
                <option value="" disabled>
                  Select a resource
                </option>
                {resources.data
                  ?.filter((r) => r.active && !r.maintenance)
                  .map((resource) => (
                    <option key={resource.id} value={resource.id}>
                      {resource.title} · {resource.category}
                    </option>
                  ))}
              </select>
            </Field>
            <Field label="Purpose">
              <input
                name="purpose"
                maxLength={255}
                required
                placeholder="What will the space be used for?"
              />
            </Field>
            <div className="form-row">
              <Field label="Participants">
                <input
                  type="number"
                  name="participants"
                  min={1}
                  required
                  defaultValue={1}
                />
              </Field>
              <Field label="Priority">
                <Priority role={user?.role} />
              </Field>
            </div>
            <div className="form-row">
              <Field label="Starts">
                <input
                  name="startAt"
                  defaultValue={
                    params.get("day") ? params.get("day") + "T09:00" : ""
                  }
                  type="datetime-local"
                  required
                />
              </Field>
              <Field label="Ends">
                <input
                  name="endAt"
                  defaultValue={
                    params.get("day") ? params.get("day") + "T10:00" : ""
                  }
                  type="datetime-local"
                  required
                />
              </Field>
            </div>
            <button
              className="button button-secondary button-full"
              type="button"
              onClick={(event) => {
                const formElement = event.currentTarget.form;
                if (formElement?.reportValidity()) void check(formElement);
              }}
            >
              <Search size={15} /> Check availability
            </button>
            {checkError && (
              <div className="inline-error">
                <CircleAlert size={15} />
                {checkError}
              </div>
            )}
            {availability?.available && (
              <div className="availability-note available">
                <CheckCircle2 size={16} />
                This resource appears available for the selected time.
              </div>
            )}
            {availability && !availability.available && (
              <div className="availability-note conflict">
                <CircleAlert size={16} />
                <div>
                  <strong>
                    {availability.reason || "Resource unavailable."}
                  </strong>
                  <span>
                    Try an alternative resource for the same interval:
                  </span>
                </div>
              </div>
            )}
            {availability && !availability.available && (
              <div className="alternative-list">
                {availability.alternatives.length ? (
                  availability.alternatives.map((resource) => (
                    <button
                      type="button"
                      className="alternative-item"
                      key={resource.id}
                      onClick={(event) => {
                        const input =
                          event.currentTarget.form?.elements.namedItem(
                            "resourceId",
                          ) as HTMLSelectElement | null;
                        if (input) input.value = String(resource.id);
                        void check(event.currentTarget.form!);
                      }}
                    >
                      <span>
                        {resource.title}
                        <small>{resource.category}</small>
                      </span>
                      <ArrowRight size={14} />
                    </button>
                  ))
                ) : (
                  <p className="helper-text">
                    No alternative resource is free in that time window.
                  </p>
                )}
              </div>
            )}
            {availability &&
              !availability.available &&
              slots.map((slot) => (
                <button
                  className="button button-secondary"
                  type="button"
                  key={slot.start_at}
                  onClick={(e) => {
                    const form = e.currentTarget.form!;
                    (
                      form.elements.namedItem("startAt") as HTMLInputElement
                    ).value = slot.start_at.slice(0, 16);
                    (
                      form.elements.namedItem("endAt") as HTMLInputElement
                    ).value = slot.end_at.slice(0, 16);
                    void check(form);
                  }}
                >
                  {formatDate(slot.start_at)} to {formatDate(slot.end_at)}
                </button>
              ))}
            <button
              className="button button-primary button-full"
              disabled={create.isPending || resources.isLoading}
            >
              {create.isPending ? "Submitting…" : "Submit booking request"}
              <ArrowRight size={15} />
            </button>
            <p className="helper-text">
              Availability is checked again by the server when you submit.
              Requests are pending until reviewed.
            </p>
          </form>
        </Panel>
        <Panel
          title="Booking history"
          action={
            <select
              aria-label="Booking status"
              className="rounded border p-2 text-sm"
              value={filter}
              onChange={(e) => {
                setFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All statuses</option>
              {[
                "PENDING",
                "APPROVED",
                "REJECTED",
                "CONFIRMED",
                "CANCELLED",
                "COMPLETED",
              ].map((x) => (
                <option key={x} value={x}>
                  {x.toLowerCase()}
                </option>
              ))}
            </select>
          }
          subtitle={`${list.length} ${admin ? "campus requests" : "requests on your account"}`}
          className="booking-list-panel"
        >
          {bookings.isLoading ? (
            <LoadingBlock />
          ) : bookings.isError ? (
            <ErrorBlock
              message={errorMessage(bookings.error)}
              retry={() => void bookings.refetch()}
            />
          ) : list.length ? (
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Resource</th>
                    {admin && <th>Requester</th>}
                    <th>When</th>
                    <th>Purpose</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {list.slice(page * 9, page * 9 + 9).map((item) => (
                    <tr key={item.id}>
                      <td>
                        <strong>
                          {resourceTitle(
                            resources.data ?? [],
                            item.resource_id,
                          )}
                        </strong>
                        <small>
                          #{item.id} · {item.participant_count} people /{" "}
                          {item.priority}
                        </small>
                      </td>
                      {admin && <td>{item.requester_name}</td>}
                      <td>
                        {formatDate(item.start_at)}
                        <small>to {formatDate(item.end_at)}</small>
                      </td>
                      <td>
                        {item.purpose}
                        <small>{item.rejection_reason}</small>
                      </td>
                      <td>
                        <StatusBadge status={item.status} />
                      </td>
                      <td>
                        <BookingActions
                          booking={item}
                          isAdmin={admin}
                          canReview={canReview}
                          busy={busyId === item.id}
                          act={(value) => {
                            if (
                              value === "CANCELLED" &&
                              !confirm("Cancel this booking?")
                            )
                              return;
                            setBusyId(item.id);
                            status.mutate({ id: item.id, value });
                          }}
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <EmptyBlock
              title="Your booking list is clear"
              description="Browse the resource directory and submit a request when you find a space."
            />
          )}
          <Pager page={page} total={list.length} change={setPage} />
        </Panel>
      </div>
    </>
  );
}
function BookingActions({
  booking,
  isAdmin,
  canReview,
  busy,
  act,
}: {
  booking: Booking;
  isAdmin: boolean;
  canReview: boolean;
  busy: boolean;
  act(value: string): void;
}) {
  const future = new Date(booking.start_at).getTime() > Date.now();
  const actions: string[] = [];
  if (booking.status === "PENDING" && canReview)
    actions.push(...(future ? ["APPROVED", "REJECTED"] : ["REJECTED"]));
  if (booking.status === "APPROVED" && future && canReview)
    actions.push("CONFIRMED");
  if (["PENDING", "APPROVED", "CONFIRMED"].includes(booking.status) && future)
    actions.push("CANCELLED");
  if (
    isAdmin &&
    ["APPROVED", "CONFIRMED"].includes(booking.status) &&
    new Date(booking.end_at).getTime() <= Date.now()
  )
    actions.push("COMPLETED");
  if (!actions.length) return <span className="muted-text">—</span>;
  return (
    <div className="row-actions">
      {actions.map((value) => (
        <button
          key={value}
          disabled={busy}
          className={`text-action ${value === "REJECTED" || value === "CANCELLED" ? "text-action-danger" : ""}`}
          onClick={() => act(value)}
        >
          {busy
            ? "…"
            : value === "APPROVED"
              ? "Approve"
              : value === "REJECTED"
                ? "Reject"
                : value === "CONFIRMED"
                  ? "Confirm"
                  : value === "COMPLETED"
                    ? "Complete"
                    : "Cancel"}
        </button>
      ))}
    </div>
  );
}

export function RequestsPage() {
  const { user } = useAuth();
  const toast = useToast();
  const client = useQueryClient();
  const admin = user?.role === "ADMIN";
  const requests = useQuery({
    queryKey: ["resource-requests"],
    queryFn: api.resourceRequests,
  });
  const resources = useQuery({
    queryKey: ["resources"],
    queryFn: api.resources,
  });
  const update = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) =>
      api.setResourceRequestStatus(id, status),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: ["resource-requests"] });
      toast("Request status updated.");
    },
    onError: (error) => toast(errorMessage(error), "error"),
  });
  const data = requests.data ?? [];
  return (
    <>
      <PageHeader
        eyebrow="RESOURCE ACCESS"
        title="Resource requests"
        description={
          admin
            ? "Review requests to access a shared campus resource."
            : "Track your requests for resource access."
        }
      />
      <Panel
        title={admin ? "Review queue" : "Your requests"}
        subtitle={`${data.length} ${data.length === 1 ? "request" : "requests"}`}
      >
        {requests.isLoading ? (
          <LoadingBlock />
        ) : requests.isError ? (
          <ErrorBlock
            message={errorMessage(requests.error)}
            retry={() => void requests.refetch()}
          />
        ) : data.length ? (
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Resource</th>
                  {admin && <th>Requester</th>}
                  <th>Requested</th>
                  <th>Status</th>
                  <th>Decision</th>
                </tr>
              </thead>
              <tbody>
                {data.map((request) => (
                  <tr key={request.id}>
                    <td>
                      <strong>
                        {resourceTitle(
                          resources.data ?? [],
                          request.resource_id,
                        )}
                      </strong>
                      <small>Request #{request.id}</small>
                    </td>
                    {admin && <td>{request.requester_name}</td>}
                    <td>{formatDate(request.requested_at)}</td>
                    <td>
                      <StatusBadge status={request.status} />
                    </td>
                    {!admin ? (
                      <td>
                        {request.status === "PENDING" && (
                          <button
                            className="text-action"
                            onClick={() => {
                              if (confirm("Cancel access request?"))
                                update.mutate({
                                  id: request.id,
                                  status: "CANCELLED",
                                });
                            }}
                          >
                            Cancel
                          </button>
                        )}
                      </td>
                    ) : (
                      <td>
                        {request.status === "PENDING" ? (
                          <div className="row-actions">
                            <button
                              className="text-action"
                              onClick={() =>
                                update.mutate({
                                  id: request.id,
                                  status: "APPROVED",
                                })
                              }
                            >
                              Approve
                            </button>
                            <button
                              className="text-action text-action-danger"
                              onClick={() =>
                                update.mutate({
                                  id: request.id,
                                  status: "REJECTED",
                                })
                              }
                            >
                              Reject
                            </button>
                          </div>
                        ) : (
                          <span className="muted-text">No action needed</span>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyBlock
            title="No resource requests yet"
            description="Request access from a resource card and track the decision here."
            action={
              <Link
                className="button button-secondary button-small"
                to="/app/resources"
              >
                Browse directory
              </Link>
            }
          />
        )}
        {!admin && (
          <p className="helper-text table-note">
            Faculty and Students can see and cancel their own pending requests.
            Admins review campus-wide requests.
          </p>
        )}
      </Panel>
    </>
  );
}

export function NotificationsPage() {
  const { user } = useAuth();
  const toast = useToast();
  const client = useQueryClient();
  const query = useQuery({
    queryKey: ["notifications", user?.id],
    queryFn: () => api.notifications(user!.id),
    enabled: Boolean(user?.id),
  });
  const mark = useMutation({
    mutationFn: api.markNotificationRead,
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: ["notifications"] });
      toast("Notification marked as read.");
    },
    onError: (error) => toast(errorMessage(error), "error"),
  });
  const rows = query.data ?? [];
  const unread = rows.filter((row) => !row.is_read).length;
  return (
    <>
      <PageHeader
        eyebrow="INBOX"
        title="Notifications"
        description="Booking updates and resource activity attached to your account."
      />
      <Panel
        title="Your notifications"
        action={
          <button
            className="text-action"
            disabled={!unread}
            onClick={() =>
              void apiClient
                .put("/me/read-all")
                .then(() =>
                  client.invalidateQueries({ queryKey: ["notifications"] }),
                )
                .catch((e) => toast(errorMessage(e), "error"))
            }
          >
            Mark all read
          </button>
        }
        subtitle={`${unread} unread · ${rows.length} total`}
      >
        {query.isLoading ? (
          <LoadingBlock />
        ) : query.isError ? (
          <ErrorBlock
            message={errorMessage(query.error)}
            retry={() => void query.refetch()}
          />
        ) : rows.length ? (
          <div className="notification-list">
            {rows.map((item) => (
              <article
                className={`notification-row ${item.is_read ? "notification-read" : ""}`}
                key={item.id}
              >
                <span
                  className={`notification-icon ${item.is_read ? "" : "notification-unread"}`}
                >
                  <Bell size={17} />
                </span>
                <div className="notification-copy">
                  <strong>{item.message}</strong>
                  <span>
                    {item.type.replaceAll("_", " ").toLowerCase()} ·{" "}
                    {formatDate(item.created_at)}
                  </span>
                </div>
                {!item.is_read && (
                  <button
                    className="text-action"
                    onClick={() => mark.mutate(item.id)}
                    disabled={mark.isPending}
                  >
                    Mark read
                  </button>
                )}
              </article>
            ))}
          </div>
        ) : (
          <EmptyBlock
            title="You're all caught up"
            description="New booking decisions and updates will show up here."
          />
        )}
      </Panel>
    </>
  );
}

export function AccountsPage() {
  const client = useQueryClient();
  const toast = useToast();
  const [error, setError] = useState("");
  const [created, setCreated] = useState<string[]>([]);
  const create = useMutation({
    mutationFn: api.createAccount,
    onSuccess: (_, values) => {
      void client.invalidateQueries({ queryKey: ["accounts"] });
      setCreated((current) => [
        `${values.fullName} · ${values.role}`,
        ...current,
      ]);
      setError("");
      toast(`${values.role} account created.`);
    },
    onError: (failure) => setError(errorMessage(failure)),
  });
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    create.mutate({
      username: String(formData.get("username")).trim(),
      password: String(formData.get("password")),
      fullName: String(formData.get("fullName")).trim(),
      role: String(formData.get("role")),
    });
    event.currentTarget.reset();
  }
  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Account provisioning"
        description="Create institution-managed Faculty and Admin accounts. Student self-registration remains public."
      />
      <Directory />
      <div className="admin-two-col">
        <Panel
          title="Create an account"
          subtitle="Credentials are submitted to CampusMesh and hashed by the backend."
        >
          <form className="form-stack" onSubmit={submit}>
            <Field label="Full name">
              <input name="fullName" required maxLength={150} />
            </Field>
            <Field label="Username">
              <input name="username" required maxLength={100} />
            </Field>
            <Field label="Role">
              <select name="role">
                <option value="FACULTY">Faculty</option>
                <option value="STUDENT">Student</option>
                <option value="ADMIN">Administrator</option>
              </select>
            </Field>
            <Field label="Initial password">
              <input
                type="password"
                name="password"
                minLength={12}
                required
                autoComplete="new-password"
              />
              <small>
                Share credentials with the account owner through your
                institution's secure channel.
              </small>
            </Field>
            {error && (
              <div className="inline-error" role="alert">
                <CircleAlert size={16} />
                {error}
              </div>
            )}
            <button
              className="button button-primary"
              disabled={create.isPending}
            >
              {create.isPending ? "Creating…" : "Create account"}
              <ArrowRight size={15} />
            </button>
          </form>
        </Panel>
        <Panel
          title="Recently created in this session"
          subtitle="This list is local to the current page; see Campus accounts for the full list."
        >
          {created.length ? (
            <div className="created-list">
              {created.map((item, index) => (
                <div className="created-row" key={`${item}-${index}`}>
                  <span className="created-check">
                    <Check size={15} />
                  </span>
                  <span>{item}</span>
                </div>
              ))}
            </div>
          ) : (
            <EmptyBlock
              title="No accounts created yet"
              description="New accounts created from this form will appear here until you leave this page."
            />
          )}
          <div className="info-note">
            <ShieldCheck size={17} />
            <span>
              Public registration always creates a Student account. Faculty and
              Admin roles are controlled here.
            </span>
          </div>
        </Panel>
      </div>
    </>
  );
}

export function ReportsPage() {
  const bookings = useQuery({ queryKey: ["bookings"], queryFn: api.bookings });
  const resources = useQuery({
    queryKey: ["resources"],
    queryFn: api.resources,
  });
  const utilization = useQuery({
    queryKey: ["utilization"],
    queryFn: api.utilization,
  });
  const toast = useToast();
  const rows = bookings.data ?? [];
  const counts = [
    "PENDING",
    "APPROVED",
    "CONFIRMED",
    "REJECTED",
    "CANCELLED",
    "COMPLETED",
  ].map((status) => ({
    status,
    count: rows.filter((item) => item.status === status).length,
  }));
  const exportBookings = () => {
    const names = new Map(
      (resources.data ?? []).map((item) => [item.id, item.title]),
    );
    const success = csvDownload(
      "campusmesh-bookings.csv",
      rows.map((row) => ({
        id: row.id,
        requester: row.requester_name,
        resource: names.get(row.resource_id) ?? row.resource_id,
        purpose: row.purpose,
        participants: row.participant_count,
        start_at: row.start_at,
        end_at: row.end_at,
        priority: row.priority,
        status: row.status,
      })),
    );
    if (success) toast("Booking CSV downloaded.");
    else toast("There are no booking rows to export yet.", "error");
  };
  const exportUtilization = () => {
    const success = csvDownload(
      "campusmesh-resource-utilization.csv",
      utilization.data ?? [],
    );
    if (success) toast("Utilization CSV downloaded.");
    else toast("There is no utilization data to export yet.", "error");
  };
  return (
    <>
      <PageHeader
        eyebrow="CAMPUS ANALYTICS"
        title="Reports"
        description="Live summaries calculated from the records returned by CampusMesh."
        action={
          <button
            className="button button-secondary"
            onClick={exportBookings}
            disabled={!bookings.data?.length}
          >
            <Download size={16} /> Export bookings CSV
          </button>
        }
      />
      <Analytics download={csvDownload} />
      <h2 className="my-4 font-semibold">All-time activity</h2>
      {(bookings.isLoading || resources.isLoading || utilization.isLoading) && (
        <LoadingBlock />
      )}
      {(bookings.isError || resources.isError || utilization.isError) && (
        <ErrorBlock
          message={errorMessage(
            bookings.error ?? resources.error ?? utilization.error,
          )}
        />
      )}
      {bookings.data && resources.data && utilization.data && (
        <>
          <div className="metric-grid">
            <Metric
              label="Resources"
              value={resources.data.length}
              hint="Current directory"
              icon={DoorOpen}
            />
            <Metric
              label="Booking requests"
              value={rows.length}
              hint="Visible to Admin"
              icon={CalendarDays}
              tone="teal"
            />
            <Metric
              label="Awaiting review"
              value={counts[0].count}
              hint="Pending status"
              icon={Clock3}
              tone="gold"
            />
            <Metric
              label="Confirmed"
              value={counts[2].count}
              hint="Confirmed bookings"
              icon={CheckCircle2}
              tone="green"
            />
          </div>
          <div className="dashboard-grid">
            <Panel
              title="Booking status"
              subtitle="Current count by lifecycle status"
            >
              <div className="status-count-list">
                {counts.map((item) => (
                  <div className="status-count-row" key={item.status}>
                    <StatusBadge status={item.status} />
                    <div className="status-count-track">
                      <span
                        style={{
                          width: rows.length
                            ? `${(item.count / rows.length) * 100}%`
                            : "0%",
                        }}
                      />
                    </div>
                    <strong>{item.count}</strong>
                  </div>
                ))}
              </div>
            </Panel>
            <Panel
              title="Resource utilization"
              subtitle="Confirmed booking count by resource"
              action={
                <button className="text-link" onClick={exportUtilization}>
                  <Download size={14} /> Export CSV
                </button>
              }
            >
              {utilization.data.length ? (
                <UtilizationChart rows={utilization.data.slice(0, 10)} />
              ) : (
                <EmptyBlock
                  title="No confirmed bookings"
                  description="This chart uses confirmed records from PostgreSQL."
                />
              )}
            </Panel>
          </div>
        </>
      )}
    </>
  );
}

export function AuditPage() {
  const [params] = useSearchParams();
  const query = useQuery({ queryKey: ["audit"], queryFn: api.auditLogs });
  const rows = (query.data ?? []).filter(
    (row) => !params.has("conflicts") || row.action === "BOOKING_CONFLICT",
  );
  return (
    <>
      <PageHeader
        action={
          <Link
            className="text-link"
            to={params.has("conflicts") ? "/app/admin/audit" : "?conflicts=1"}
          >
            {params.has("conflicts") ? "All events" : "Conflicts only"}
          </Link>
        }
        eyebrow="SECURITY & OPERATIONS"
        title="Audit log"
        description="Administrative events recorded by CampusMesh. Access is restricted to Admin accounts."
      />
      <Panel
        title="Recent audit events"
        subtitle={`${rows.length} events returned by the API`}
      >
        {query.isLoading ? (
          <LoadingBlock />
        ) : query.isError ? (
          <ErrorBlock
            message={errorMessage(query.error)}
            retry={() => void query.refetch()}
          />
        ) : rows.length ? (
          <AuditTable rows={rows} />
        ) : (
          <EmptyBlock
            title="No audit events"
            description="Recorded activity will appear here when supported operations write audit events."
          />
        )}
      </Panel>
    </>
  );
}
function AuditTable({ rows }: { rows: AuditEntry[] }) {
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            <th>Action</th>
            <th>Actor ID</th>
            <th>Entity</th>
            <th>Details</th>
            <th>When</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>
                <strong>{row.action.replaceAll("_", " ").toLowerCase()}</strong>
                <small>Event #{row.id}</small>
              </td>
              <td>{row.user_id ?? "System"}</td>
              <td>
                {row.entity_type}
                {row.entity_id && ` #${row.entity_id}`}
              </td>
              <td className="audit-details">{row.details || "—"}</td>
              <td>{formatDate(row.created_at)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function NotFoundPage() {
  return (
    <div className="not-found">
      <span className="eyebrow">404 · PAGE NOT FOUND</span>
      <h1>This page isn't on the map.</h1>
      <p>It may have moved or you may not have access to it.</p>
      <Link className="button button-primary" to="/app">
        Back to overview <ArrowRight size={15} />
      </Link>
    </div>
  );
}
