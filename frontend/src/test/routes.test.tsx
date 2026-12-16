import { fireEvent, cleanup } from "@testing-library/react";
import { RegisterPage, LoginPage } from "../pages";
import { api } from "../api";
import { vi } from "vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, expect, it } from "vitest";
import type { ReactNode } from "react";
import { AuthProvider } from "../auth";
import { ProtectedLayout, RequireRole } from "../components";
import { LandingPage } from "../pages";

function renderWithAuth(ui: ReactNode, path = "/") {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AuthProvider>
        <MemoryRouter initialEntries={[path]}>{ui}</MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  sessionStorage.clear();
});

it("shows public entry points without making an API request", () => {
  renderWithAuth(<LandingPage />);
  expect(
    screen.getByRole("heading", { name: /make room for/i }),
  ).toBeInTheDocument();
  expect(
    screen.getByRole("link", { name: /create student account/i }),
  ).toHaveAttribute("href", "/register");
});

it("redirects a visitor from a protected page to sign in", async () => {
  renderWithAuth(
    <Routes>
      <Route element={<ProtectedLayout />}>
        <Route path="/private" element={<p>Private data</p>} />
      </Route>
      <Route path="/login" element={<p>Sign in page</p>} />
    </Routes>,
    "/private",
  );
  expect(await screen.findByText("Sign in page")).toBeInTheDocument();
  expect(screen.queryByText("Private data")).not.toBeInTheDocument();
});

it("keeps Admin navigation unavailable to a Student role", async () => {
  sessionStorage.setItem(
    "campusmesh.session",
    JSON.stringify({
      id: 3,
      username: "student",
      full_name: "Student Name",
      role: "STUDENT",
      token: "test-token",
    }),
  );
  renderWithAuth(
    <Routes>
      <Route path="/app" element={<p>Student overview</p>} />
      <Route
        path="/admin"
        element={
          <RequireRole roles={["ADMIN"]}>
            <p>Admin accounts</p>
          </RequireRole>
        }
      />
    </Routes>,
    "/admin",
  );
  expect(await screen.findByText("Student overview")).toBeInTheDocument();
  expect(screen.queryByText("Admin accounts")).not.toBeInTheDocument();
});

it("blocks mismatched passwords before registration", async () => {
  const register = vi.spyOn(api, "register");
  renderWithAuth(<RegisterPage />);
  const field = screen.getByLabelText(/Confirm password/);
  fireEvent.change(field, { target: { value: "mismatching password" } });
  fireEvent.submit(field.closest("form")!);
  expect(await screen.findByRole("alert")).toHaveTextContent("do not match");
  expect(register).not.toHaveBeenCalled();
});
it("persists the signed-in identity and redirects", async () => {
  const login = vi.spyOn(api, "login").mockResolvedValue({
    id: 2,
    username: "lecturer",
    full_name: "QA Faculty",
    role: "FACULTY",
    token: "test-only",
  });
  renderWithAuth(
    <Routes>
      <Route path="/" element={<LoginPage />} />
      <Route path="/app" element={<p>Account home</p>} />
    </Routes>,
  );
  fireEvent.change(screen.getByLabelText("Username"), {
    target: { value: "lecturer" },
  });
  fireEvent.change(screen.getByLabelText("Password"), {
    target: { value: "test input" },
  });
  fireEvent.click(screen.getByRole("button", { name: "Sign in" }));
  expect(await screen.findByText("Account home")).toBeInTheDocument();
  expect(login).toHaveBeenCalledWith("lecturer", "test input");
  expect(sessionStorage.getItem("campusmesh.session")).toContain("FACULTY");
});
