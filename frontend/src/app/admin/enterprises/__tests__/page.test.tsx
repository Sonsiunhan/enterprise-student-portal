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
HTMLDialogElement.prototype.showModal = function () {
  this.open = true;
};
HTMLDialogElement.prototype.close = function () {
  this.open = false;
};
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
it("requires a note before rejecting an application", async () => {
  const x = {
    userId: 7,
    companyName: "ABC",
    verificationStatus: "PENDING_VERIFICATION",
  };
  vi.spyOn(apiClient, "get").mockImplementation(async (path) =>
    path.endsWith("/7") ? x : { items: [x], totalPages: 1, totalElements: 1 }
  );
  const save = vi.spyOn(apiClient, "patch").mockResolvedValue(x);
  render(<Page />);
  fireEvent.click(await screen.findByText("Xem chi tiết"));
  fireEvent.click(await screen.findByRole("button", { name: "Từ chối" }));
  expect(await screen.findByRole("alert")).toHaveTextContent("lý do");
  expect(save).not.toHaveBeenCalled();
  change("Lý do phản hồi", "Thiếu hồ sơ");
  click("Từ chối");
  await waitFor(() =>
    expect(save).toHaveBeenCalledWith("/admin/enterprises/7/verify", {
      decision: "REJECTED",
      note: "Thiếu hồ sơ",
    })
  );
});
