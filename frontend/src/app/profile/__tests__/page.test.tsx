import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import Page from "../page";
import { apiClient } from "@/lib/api-client";

vi.mock("next/navigation", () => ({
  useSearchParams: () => new URLSearchParams("tab=password"),
}));

vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    hasPermission: () => true,
    user: { id: 1 },
    refreshUser: vi.fn(),
  }),
}));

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

it("keeps the form open on a password mismatch", async () => {
  vi.spyOn(apiClient, "get").mockResolvedValue({
    fullName: "An",
    role: "STUDENT",
    email: "a@example.com",
  });
  const save = vi.spyOn(apiClient, "put").mockResolvedValue(undefined);
  render(<Page />);
  await screen.findByLabelText(/Mật khẩu hiện tại/i);
  change("Mật khẩu hiện tại", "current123");
  change("Mật khẩu mới", "newpass123");
  change("Xác nhận mật khẩu mới", "wrongpass");
  click("Đổi mật khẩu");
  expect(await screen.findByRole("alert")).toHaveTextContent("không khớp");
  expect(save).not.toHaveBeenCalled();
  change("Xác nhận mật khẩu mới", "newpass123");
  click("Đổi mật khẩu");
  await waitFor(() =>
    expect(save).toHaveBeenCalledWith("/profile/password", {
      currentPassword: "current123",
      newPassword: "newpass123",
      confirmPassword: "newpass123",
    })
  );
});
