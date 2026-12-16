import { chromium } from "playwright-core";
import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
const password = process.env.QA_PASSWORD;
assert(password && process.env.CAMPUS_QA === "isolated");
const origin = process.env.QA_UI || "http://localhost:5173";
assert(["localhost", "127.0.0.1"].includes(new URL(origin).hostname));
const browser = await chromium.launch({ channel: "chrome", headless: true });
const key = "lab" + randomUUID().slice(0, 8);
const student = await browser.newPage({
  baseURL: origin,
  viewport: { width: 390, height: 844 },
});
const admin = await browser.newPage({
  baseURL: origin,
  viewport: { width: 1440, height: 900 },
});
const faculty = await browser.newPage({
  baseURL: origin,
  viewport: { width: 820, height: 1000 },
});
const errors = [];
for (const page of [student, admin, faculty]) {
  page.on("response", (r) => {
    if (r.status() >= 500) errors.push(new URL(r.url()).pathname);
  });
  page.on("pageerror", (err) => errors.push(err.name));
  page.setDefaultTimeout(12000);
}
const fill = async (page, values) => {
  for (const [k, v] of Object.entries(values))
    await page.locator('[name="' + k + '"]').fill(v);
};
const button = (page, name) => page.getByRole("button", { name, exact: true });
async function login(page, username) {
  await page.goto("/login");
  await fill(page, { username, password });
  await button(page, "Sign in").click();
  await page.waitForURL("**/app");
}
async function fits(page) {
  assert(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth + 1,
    ),
    "Page exceeds viewport: " + page.url(),
  );
}
try {
  await student.goto("/register");
  await fill(student, {
    username: key,
    fullName: "QA Student",
    password,
    confirm: password,
  });
  await button(student, "Create Student account").click();
  await student.waitForURL("**/login");
  await login(student, key);
  await fits(student);
  await student.goto("/app/admin/accounts");
  await student.waitForURL("**/app");
  console.log(
    "PASS registration, student login, mobile dashboard and route protection",
  );
  await login(admin, "qamanager");
  await admin.getByText("Most used resources").waitFor();
  await admin.goto("/app/resources");
  await button(admin, "Add resource").click();
  await fill(admin, {
    title: key,
    category: key,
    owner: "Science",
    capacity: "24",
  });
  await button(admin.getByRole("dialog"), "Add resource").click();
  await admin.getByRole("dialog").waitFor({ state: "hidden" });
  await student.goto("/app/resources");
  await student.getByLabel("Search resources").fill(key);
  await student.getByRole("link", { name: key, exact: true }).click();
  await student.getByLabel("Schedule date").fill("2099-04-05");
  await button(student, "Use this date").click();
  await student.waitForURL("**/bookings?*");
  await student
    .locator("select[name=resourceId] option", { hasText: key })
    .waitFor({ state: "attached" });
  await fill(student, {
    purpose: key,
    startAt: "2099-04-05T10:00",
    endAt: "2099-04-05T11:00",
  });
  await button(student, "Check availability").click();
  await student.getByText(/appears available/).waitFor();
  await button(student, "Submit booking request").click();
  await student
    .locator("tbody tr")
    .filter({ hasText: key })
    .getByText("pending")
    .waitFor();
  await fits(student);
  console.log("PASS directory, availability and booking");
  await admin.goto("/app/bookings");
  const row = admin.locator("tbody tr").filter({ hasText: key });
  await button(row, "Approve").click();
  await row.getByText("approved", { exact: true }).waitFor();
  await fits(admin);
  await student.goto("/app/notifications");
  await student
    .getByText(/booking approved \(resource/i)
    .first()
    .waitFor();
  await button(student, "Mark all read").click();
  await student.getByText(/^0 unread/).waitFor();
  console.log("PASS approval and inbox");
  await student.goto("/app/bookings");
  await student
    .locator("select[name=resourceId]")
    .selectOption({ label: key + " · " + key });
  await fill(student, {
    purpose: key,
    startAt: "2099-04-05T10:00",
    endAt: "2099-04-05T11:00",
  });
  await button(student, "Submit booking request").click();
  await student.getByText(/overlaps this time/).waitFor();
  await student
    .locator("#booking-form button")
    .filter({ hasText: /2099/ })
    .first()
    .click();
  await student.getByText(/appears available/).waitFor();
  assert.equal(
    await student.locator("[name=startAt]").inputValue(),
    "2099-04-05T11:00",
  );
  student.once("dialog", (d) => d.accept());
  await button(student, "Cancel").click();
  await student.locator("tbody").getByText("cancelled").waitFor();
  await admin.goto("/app/admin/reports");
  const download = admin.waitForEvent("download");
  await button(admin, "Export hours CSV").click();
  assert((await download).suggestedFilename().endsWith(".csv"));
  await admin.goto("/app/settings");
  await button(admin, "Save policy").click();
  await admin.getByText("Scheduling policy saved").waitFor();
  await admin.goto("/app/admin/accounts");
  await fill(admin, { username: key + "f", fullName: "QA Faculty", password });
  await button(admin, "Create account").click();
  await admin.getByText("FACULTY account created.").waitFor();
  await login(faculty, key + "f");
  await faculty.getByText(/Plan teaching sessions/).waitFor();
  await fits(faculty);
  await faculty.goto("/app/bookings");
  await faculty.locator("[name=priority]").selectOption("ACADEMIC_HIGH");
  await fits(faculty);
  console.log(
    "PASS faculty dashboard, tablet layout, policy, account provisioning and CSV",
  );
  assert.deepEqual(errors, []);
  console.log(
    "PASS conflict, alternative time, cancellation and browser errors check",
  );
} finally {
  await browser.close();
}
