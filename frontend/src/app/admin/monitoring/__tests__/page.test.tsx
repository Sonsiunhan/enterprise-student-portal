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
it("sends the active audit filters to the export endpoint", async () => {
  vi.spyOn(apiClient, "get").mockResolvedValue({
    items: [{ id: 8, action: "LOGIN", responseStatus: 200 }],
    totalPages: 1,
  });
  const request = vi
    .fn()
    .mockResolvedValue(new Response("denied", { status: 403 }));
  vi.stubGlobal("fetch", request);
  render(<Page />);
  await screen.findByText("LOGIN");
  change("Mã hành động", "LOGIN");
  click("Lọc nhật ký");
  await screen.findByText("LOGIN");
  change("Định dạng", "XLSX");
  click("Xuất báo cáo nhật ký");
  expect(await screen.findByRole("alert")).toHaveTextContent("Không tải được");
  expect(request).toHaveBeenCalledWith(
    expect.stringContaining(
      "/admin/audit-logs/export?format=XLSX&action=LOGIN"
    ),
    expect.anything()
  );
});
it("submits a new incident", async () => {
  vi.spyOn(apiClient, "get").mockResolvedValue({ items: [], totalPages: 0 });
  const save = vi.spyOn(apiClient, "post").mockResolvedValue({});
  render(<Page />);
  click("Sự cố");
  click("Ghi nhận sự cố");
  change("Tiêu đề", "Lỗi");
  change("Mô tả", "Mất kết nối");
  click("Lưu sự cố");
  await waitFor(() =>
    expect(save).toHaveBeenCalledWith(
      "/admin/incidents",
      expect.objectContaining({ severity: "LOW", title: "Lỗi" })
    )
  );
});
it("downloads a CSV file after a successful export", async () => {
  vi.spyOn(apiClient, "get").mockResolvedValue({
    items: [{ id: 1, action: "LOGIN" }],
    totalPages: 1,
  });
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValue(
        new Response("id,name", { headers: { "content-type": "text/csv" } })
      )
  );
  const create = vi.fn(() => "blob:audit");
  vi.stubGlobal(
    "URL",
    class extends URL {
      static createObjectURL = create;
    }
  );
  const download = vi
    .spyOn(HTMLAnchorElement.prototype, "click")
    .mockImplementation(() => {});
  render(<Page />);
  await screen.findByText("LOGIN");
  click("Xuất báo cáo nhật ký");
  await waitFor(() => expect(download).toHaveBeenCalledOnce());
  expect(create).toHaveBeenCalledOnce();
  expect((download.mock.instances[0] as HTMLAnchorElement).download).toMatch(
    /\.csv$/
  );
});
