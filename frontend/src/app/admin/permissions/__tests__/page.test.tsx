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

it("only updates changed roles and protects essential permissions", async () => {
  const permission = { id: 8, code: "USER_MANAGE", name: "Quản lý tài khoản" };
  vi.spyOn(apiClient, "get").mockImplementation(async (path) =>
    path.endsWith("roles")
      ? [
          { id: 1, code: "ADMIN", permissions: [permission] },
          { id: 2, code: "LECTURER", permissions: [] },
        ]
      : [permission]
  );
  const save = vi
    .spyOn(apiClient, "put")
    .mockResolvedValue({ id: 2, code: "LECTURER", permissions: [permission] });
  render(<Page />);
  expect(await screen.findByLabelText(/· Quản trị viên/)).toBeDisabled();
  fireEvent.click(screen.getByLabelText(/· Giảng viên/));
  click("Lưu cấu hình phân quyền");
  await waitFor(() =>
    expect(save).toHaveBeenCalledWith("/admin/roles/2/permissions", {
      permissionIds: [8],
    })
  );
  expect(save).toHaveBeenCalledTimes(1);
});
