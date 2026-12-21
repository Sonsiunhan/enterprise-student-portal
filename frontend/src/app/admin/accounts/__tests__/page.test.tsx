import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import Page from "../page";
import { apiClient } from "@/lib/api-client";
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

it("does not lock an account until confirmed", async () => {
  vi.spyOn(apiClient, "get").mockResolvedValue({
    items: [{ id: 5, role: "STUDENT", fullName: "An", status: "ACTIVE" }],
    totalPages: 1,
    totalElements: 1,
  });
  const save = vi.spyOn(apiClient, "patch").mockResolvedValue({});
  render(<Page />);
  fireEvent.click(await screen.findByText("Khóa"));
  expect(save).not.toHaveBeenCalled();
  click("Xác nhận khóa");
  await waitFor(() =>
    expect(save).toHaveBeenCalledWith("/admin/accounts/5/status", {
      status: "LOCKED",
    })
  );
});
