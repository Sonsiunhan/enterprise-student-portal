import { fireEvent, render, screen } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import Page from "../page";

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});
function click(name: string) {
  fireEvent.click(screen.getByRole("button", { name }));
}
function change(label: string, value: string) {
  fireEvent.change(
    screen.getByLabelText((s) => s.replace("*", "").trim() === label),
    { target: { value } }
  );
}
import { ApiClientError } from "@/lib/api-client";
const session: { user: null | { role: string } } = { user: null };
const login = vi.fn(),
  replace = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({ login, user: session.user, isLoading: false }),
}));
it("shows the lock period after repeated failures", async () => {
  login.mockRejectedValueOnce(
    new ApiClientError(423, "ACCOUNT_LOCKED", "locked")
  );
  render(<Page />);
  change("Email", "a@b.vn");
  change("Mật khẩu", "wrong");
  click("Đăng nhập");
  expect(await screen.findByRole("alert")).toHaveTextContent("15 phút");
  expect(login).toHaveBeenCalledWith({ email: "a@b.vn", password: "wrong" });
});

it.each([
  ["ADMIN", "/admin/enterprises"],
  ["STUDENT", "/student/assignments"],
  ["ENTERPRISE", "/enterprise/requirements"],
  ["LECTURER", "/lecturer/requirements"],
])("redirects %s to its home", (role, route) => {
  session.user = { role };
  render(<Page />);
  expect(replace).toHaveBeenLastCalledWith(route);
  session.user = null;
});
