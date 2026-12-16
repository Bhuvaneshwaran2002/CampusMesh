import { useToast, formatDate } from "./hooks";
import { PolicyEditor } from "./Operations";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { apiClient, errorMessage } from "./api";
import { useAuth } from "./hooks";
import { Panel } from "./components";
import { useState } from "react";

export function Settings() {
  const { user, signOut } = useAuth();
  const toast = useToast();
  return (
    <>
      {user?.role === "ADMIN" && <PolicyEditor />}
      <Panel title="Profile and security">
        <p>
          {user?.username} / {user?.role}
        </p>
        {["Name", "Password"].map((label) => (
          <form
            key={label}
            className="form-stack"
            onSubmit={async (e) => {
              e.preventDefault();
              const form = e.currentTarget;
              const body = new URLSearchParams();
              new FormData(form).forEach((v, k) => body.set(k, String(v)));
              try {
                await apiClient.put(
                  label === "Name" ? "/me" : "/me/password",
                  body,
                );
                toast("Saved. Sign in again to continue.");
                signOut();
              } catch (err) {
                toast(errorMessage(err), "error");
              }
            }}
          >
            {label === "Name" ? (
              <label className="field">
                Full name
                <input
                  name="fullName"
                  defaultValue={user?.full_name}
                  required
                  maxLength={150}
                />
              </label>
            ) : (
              <>
                <label className="field">
                  Current password
                  <input
                    name="currentPassword"
                    type="password"
                    required
                    autoComplete="current-password"
                  />
                </label>
                <label className="field">
                  New password (12 characters minimum)
                  <input
                    name="newPassword"
                    type="password"
                    required
                    minLength={12}
                    autoComplete="new-password"
                  />
                </label>
              </>
            )}
            <button className="button button-primary">
              Change {label.toLowerCase()}
            </button>
          </form>
        ))}
      </Panel>
    </>
  );
}

export function Directory() {
  const { user } = useAuth();
  const toast = useToast();
  const client = useQueryClient();
  const query = useQuery({
    queryKey: ["accounts"],
    queryFn: async () =>
      (
        await apiClient.get<
          { id: number; username: string; role: string; active: boolean }[]
        >("/admin/users")
      ).data,
  });
  return (
    <Panel title="Campus accounts">
      {query.isError && <p>{errorMessage(query.error)}</p>}
      {query.data?.map((row) => (
        <form
          className="toolbar"
          key={row.id}
          onSubmit={async (e) => {
            e.preventDefault();
            const data = new FormData(e.currentTarget);
            if (
              !confirm(
                "Update access for " +
                  row.username +
                  " and end their sessions?",
              )
            )
              return;
            try {
              await apiClient.put(
                "/admin/users/" + row.id,
                new URLSearchParams({
                  role: String(data.get("role")),
                  active: String(data.has("active")),
                }),
              );
              await client.invalidateQueries({ queryKey: ["accounts"] });
              toast("Access updated");
            } catch (err) {
              toast(errorMessage(err), "error");
            }
          }}
        >
          <strong>{row.username}</strong>
          <select
            name="role"
            aria-label={"Role for " + row.username}
            defaultValue={row.role}
            disabled={row.id === user?.id}
          >
            {["ADMIN", "FACULTY", "STUDENT"].map((role) => (
              <option key={role}>{role}</option>
            ))}
          </select>
          <label className="field">
            <input
              type="checkbox"
              disabled={row.id === user?.id}
              name="active"
              defaultChecked={row.active}
            />{" "}
            Active
          </label>
          <button
            className="button button-secondary"
            disabled={row.id === user?.id}
          >
            Save
          </button>
        </form>
      ))}
    </Panel>
  );
}

export function Schedule({
  choose,
  resourceId,
}: {
  resourceId?: number;
  choose: (day: string) => void;
}) {
  const [day, setDay] = useState(
    new Date(Date.now() - new Date().getTimezoneOffset() * 60000)
      .toISOString()
      .slice(0, 10),
  );
  const q = useQuery({
    queryKey: ["schedule", day],
    enabled: !!day,
    queryFn: async () =>
      (
        await apiClient.get<
          {
            id: number;
            status: string;
            resource_id: number;
            resource_title: string;
            start_at: string;
            end_at: string;
          }[]
        >("/booking-requests/schedule", { params: { day } })
      ).data,
  });
  const rows = q.data?.filter(
    (row) => !resourceId || row.resource_id === resourceId,
  );
  return (
    <Panel
      title="Availability calendar"
      subtitle="Occupied times include pending requests. Check the form for opening hours and maintenance."
    >
      <div className="toolbar">
        <input
          className="border rounded p-2"
          type="date"
          aria-label="Schedule date"
          value={day}
          onChange={(e) => setDay(e.target.value)}
        />
        <button
          disabled={!day}
          className="button button-secondary"
          onClick={() => choose(day)}
        >
          Use this date
        </button>
      </div>
      {q.isError ? (
        <p>{errorMessage(q.error)}</p>
      ) : rows?.length === 0 ? (
        <p>No active bookings on this day.</p>
      ) : (
        rows?.map((r) => (
          <p key={r.id}>
            {r.resource_title} / {r.status.toLowerCase()} /{" "}
            {formatDate(r.start_at)} to {formatDate(r.end_at)}
          </p>
        ))
      )}
    </Panel>
  );
}
