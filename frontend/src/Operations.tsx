import { usePolicy, useToast } from "./hooks";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { apiClient, errorMessage } from "./api";
import { ErrorBlock, LoadingBlock, Panel } from "./components";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  ResponsiveContainer,
  Tooltip,
  CartesianGrid,
} from "recharts";
import { Link } from "react-router-dom";

const priorities = ["LOW", "NORMAL", "HIGH", "ACADEMIC_HIGH"];
export function Priority({ role }: { role?: string }) {
  const { data } = usePolicy();
  const limit =
    role === "ADMIN"
      ? 3
      : role === "FACULTY"
        ? data?.faculty_priority
        : data?.student_priority;
  return (
    <select
      key={limit}
      name="priority"
      defaultValue={limit === 0 ? "LOW" : "NORMAL"}
    >
      {priorities.slice(0, (limit ?? 1) + 1).map((p) => (
        <option key={p} value={p}>
          {p.toLowerCase().replace("_", " ")}
        </option>
      ))}
    </select>
  );
}
export function PolicyEditor() {
  const q = usePolicy(),
    client = useQueryClient(),
    toast = useToast();
  if (q.isError) return <ErrorBlock message={errorMessage(q.error)} />;
  if (!q.data) return <LoadingBlock />;
  return (
    <Panel
      title="Scheduling policy"
      subtitle="Limits apply to new requests. Existing reservations keep their place."
    >
      <form
        className="toolbar"
        onSubmit={async (e) => {
          e.preventDefault();
          const fields = new FormData(e.currentTarget);
          try {
            await apiClient.put(
              "/admin/scheduling",
              Object.fromEntries(
                Array.from(fields, ([name, value]) => [name, Number(value)]),
              ),
            );
            await client.invalidateQueries({ queryKey: ["policy"] });
            toast("Scheduling policy saved");
          } catch (err) {
            toast(errorMessage(err), "error");
          }
        }}
      >
        <label className="field">
          Maximum hours
          <input
            type="number"
            required
            min="1"
            max="24"
            defaultValue={q.data.max_hours}
            name="maxHours"
          />
        </label>
        {(["student", "faculty"] as const).map((role) => (
          <label key={role} className="field capitalize">
            {role} priority limit
            <select
              name={role + "Priority"}
              defaultValue={
                q.data[
                  role === "student" ? "student_priority" : "faculty_priority"
                ]
              }
            >
              {priorities.map((p, i) => (
                <option key={p} value={i}>
                  {p.replace("_", " ")}
                </option>
              ))}
            </select>
          </label>
        ))}
        <button className="button button-primary">Save policy</button>
      </form>
    </Panel>
  );
}
type Report = {
  totals: Record<string, number>;
  trends: { day: string; bookings: number }[];
  utilization: {
    resource_id: number;
    resource_title: string;
    hours: number;
    booking_count: number;
  }[];
};
function date(offset: number) {
  const today = new Date();
  today.setDate(today.getDate() + offset);
  return new Date(today.getTime() - today.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 10);
}
export function Analytics({
  download,
}: {
  download?: (name: string, rows: object[]) => boolean;
}) {
  const [from, setFrom] = useState(date(-30)),
    [to, setTo] = useState(date(30));
  const valid = !!from && !!to && from <= to;
  const q = useQuery({
    queryKey: ["analytics", from, to],
    enabled: valid,
    queryFn: async () =>
      (
        await apiClient.get<Report>("/admin/analytics", {
          params: { from, to },
        })
      ).data,
  });
  const data = q.data;
  return (
    <Panel
      title="Campus activity"
      subtitle="Bookings by start date, conflicts by attempt date. Directory and account counts are current."
    >
      <div className="toolbar">
        <label className="field">
          From
          <input
            type="date"
            value={from}
            onChange={(e) => setFrom(e.target.value)}
          />
        </label>
        <label className="field">
          Through
          <input
            type="date"
            value={to}
            onChange={(e) => setTo(e.target.value)}
          />
        </label>
        {download ? (
          <button
            className="button button-secondary"
            disabled={!data?.utilization.length}
            onClick={() =>
              download(
                "utilization-" + from + "-" + to + ".csv",
                data?.utilization ?? [],
              )
            }
          >
            Export hours CSV
          </button>
        ) : (
          <Link className="text-link" to="/app/admin/reports">
            All reports
          </Link>
        )}
        <Link className="text-link" to="/app/admin/audit?conflicts=1">
          Review conflicts
        </Link>
      </div>
      {!valid ? (
        <p role="alert">Select an ordered date range.</p>
      ) : q.isError ? (
        <ErrorBlock message={errorMessage(q.error)} />
      ) : !data ? (
        <LoadingBlock />
      ) : (
        <>
          <dl className="summary-grid">
            {Object.entries(data.totals).map(([key, value]) => (
              <div key={key}>
                <dt>{key.replaceAll("_", " ")}</dt>
                <dd>{value}</dd>
              </div>
            ))}
          </dl>
          <div className="dashboard-grid">
            <div className="min-w-0">
              <h3>Booking trend</h3>
              {data.trends.length ? (
                <div className="chart-wrap">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.trends}>
                      <CartesianGrid vertical={false} stroke="#e4edf2" />
                      <XAxis
                        dataKey="day"
                        fontSize={11}
                        tickFormatter={(s) => s.slice(5)}
                      />
                      <YAxis allowDecimals={false} width={32} />
                      <Tooltip />
                      <Bar
                        dataKey="bookings"
                        fill="#2563df"
                        radius={[4, 4, 0, 0]}
                      />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              ) : (
                <p>No bookings start in this range.</p>
              )}
            </div>
            <div className="min-w-0">
              <h3>Most used resources</h3>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>Resource</th>
                      <th>Bookings</th>
                      <th>Hours</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.utilization.slice(0, 6).map((r) => (
                      <tr key={r.resource_id}>
                        <td>{r.resource_title}</td>
                        <td>{r.booking_count}</td>
                        <td>{Number(r.hours).toFixed(1)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </>
      )}
    </Panel>
  );
}
export function Pager({
  page,
  total,
  change,
}: {
  page: number;
  total: number;
  change: (n: number) => void;
}) {
  if (total <= 9) return null;
  return (
    <div className="toolbar justify-center">
      <button
        className="text-link"
        disabled={!page}
        onClick={() => change(page - 1)}
      >
        Previous
      </button>
      <span>
        Page {page + 1} of {Math.ceil(total / 9)}
      </span>
      <button
        className="text-link"
        disabled={(page + 1) * 9 >= total}
        onClick={() => change(page + 1)}
      >
        Next
      </button>
    </div>
  );
}
