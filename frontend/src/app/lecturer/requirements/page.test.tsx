import { render, screen, fireEvent, within } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import RequirementsPage from "./page";

const hasPermission = vi.hoisted(() =>
  vi.fn((code: string) =>
    ["REQUIREMENT_SEARCH", "REQUIREMENT_RECEIVE"].includes(code)
  )
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({ hasPermission }),
}));
afterEach(() => {
  hasPermission.mockReset();
  vi.restoreAllMocks();
});
const summary = {
  id: 12,
  title: "Kho hàng",
  domainTag: "Logistics",
  companyName: "ABC",
  registrationOpen: true,
  status: "PUBLISHED",
};
const page = {
  items: [summary],
  page: 0,
  totalElements: 1,
  totalPages: 1,
  hasNext: false,
};
const detail = {
  ...summary,
  milestones: [
    {
      id: 2,
      title: "Phân tích",
      deliverableDescription: "Sơ đồ lớp",
      dueOffsetDays: 7,
    },
  ],
};
const reception = {
  requirementId: 12,
  receptionId: 99,
  requirementTitle: summary.title,
  requirementStatus: "PUBLISHED",
  receivedAt: "2026-01-01T00:00:00Z",
  assignedToClass: false,
};
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
const change = (label: RegExp, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });

it("gửi bộ lọc, chuyển trang và xóa bộ lọc", async () => {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce(page)
    .mockResolvedValueOnce({ ...page, totalPages: 2, hasNext: true })
    .mockResolvedValueOnce({ ...page, page: 1, totalPages: 2, items: [] })
    .mockResolvedValue(page);
  render(<RequirementsPage />);
  await screen.findByText("Kho hàng");
  change(/Từ khóa/, " kho & vận ");
  change(/Lĩnh vực/, "Logistics");
  change(/Doanh nghiệp/, "ABC");
  change(/Mã doanh nghiệp/, "42");
  fireEvent.click(screen.getByRole("checkbox"));
  click("Tìm kiếm");
  await screen.findByText("Trang sau");
  click("Trang sau");
  await screen.findByText("Không tìm thấy yêu cầu");
  expect(
    Object.fromEntries(
      new URL(get.mock.calls[2][0], "http://localhost").searchParams
    )
  ).toMatchObject({
    keyword: "kho & vận",
    domainTag: "Logistics",
    enterpriseName: "ABC",
    enterpriseId: "42",
    openOnly: "true",
    page: "1",
  });
  click("Xem tất cả");
  await screen.findByText("Kho hàng");
  expect(get).toHaveBeenLastCalledWith("/requirements?page=0&size=9");
});

import { ToastProvider } from "@/contexts/toast-context";

const renderPage = () =>
  render(
    <ToastProvider>
      <RequirementsPage />
    </ToastProvider>
  );

it("xem mốc, kiểm tra ghi chú và tiếp nhận", async () => {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce(page)
    .mockResolvedValueOnce(detail)
    .mockResolvedValueOnce([reception]);
  const post = vi.spyOn(apiClient, "post").mockResolvedValue(reception);
  renderPage();
  fireEvent.click(await screen.findByText("Kho hàng"));
  await screen.findByText("Sơ đồ lớp");
  expect(get).toHaveBeenLastCalledWith("/requirements/12");
  change(/Ghi chú/, "a".repeat(2001));
  click("Tiếp nhận yêu cầu");
  expect(post).not.toHaveBeenCalled();
  expect(screen.queryByRole("dialog")).toBeNull();
  change(/Ghi chú/, " Lớp A ");
  click("Tiếp nhận yêu cầu");
  const dialog = screen.getByRole("dialog");
  expect(dialog).toHaveTextContent("Kho hàng");
  expect(post).not.toHaveBeenCalled();
  click("Hủy bỏ");
  expect(screen.queryByRole("dialog")).toBeNull();
  expect(post).not.toHaveBeenCalled();
  click("Tiếp nhận yêu cầu");
  click("Xác nhận");
  await screen.findByText("Hủy tiếp nhận");
  expect(post).toHaveBeenCalledTimes(1);
  expect(post).toHaveBeenCalledWith("/requirements/12/receive", {
    notes: "Lớp A",
  });
  expect(get).toHaveBeenLastCalledWith("/requirements/received");
});

it.each([{ registrationOpen: false }, { receivedByCurrentLecturer: true }])(
  "chặn tiếp nhận khi %o",
  async (flags) => {
    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce(page)
      .mockResolvedValueOnce({ ...detail, ...flags });
    renderPage();
    fireEvent.click(await screen.findByText("Kho hàng"));
    await screen.findByText("Sơ đồ lớp");
    expect(screen.queryByText("Tiếp nhận yêu cầu")).toBeNull();
  }
);

it.each([true, false])(
  "xác nhận hủy và cập nhật danh sách, xung đột %s",
  async (conflict) => {
    const assigned = { ...reception, assignedToClass: true };
    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce(page)
      .mockResolvedValueOnce([reception])
      .mockResolvedValueOnce(conflict ? [assigned] : []);
    const remove = vi.spyOn(apiClient, "delete");
    if (conflict)
      remove.mockRejectedValue(
        new ApiClientError(409, "CONFLICT", "Không thể hủy")
      );
    else remove.mockResolvedValue(undefined);
    renderPage();
    await screen.findByText("Kho hàng");
    click("Đã tiếp nhận");
    fireEvent.click(await screen.findByText("Hủy tiếp nhận"));
    click("Hủy bỏ");
    expect(remove).not.toHaveBeenCalled();
    click("Hủy tiếp nhận");
    fireEvent.click(within(screen.getByRole("dialog")).getByText("Xác nhận"));
    await screen.findByText(
      conflict ? "Đã giao cho lớp" : "Chưa tiếp nhận yêu cầu nào"
    );
    expect(remove).toHaveBeenCalledWith("/requirements/12/receive");
    expect(screen.queryByText("Hủy tiếp nhận")).toBeNull();
    if (conflict) expect(screen.getByText("Không thể hủy")).toBeVisible();
  }
);

it("không gọi API khi thiếu cả hai quyền", () => {
  hasPermission.mockReturnValue(false);
  const get = vi.spyOn(apiClient, "get");
  renderPage();
  expect(screen.getByText(/không có quyền/)).toBeVisible();
  expect(get).not.toHaveBeenCalled();
});
it("chỉ có quyền tìm kiếm thì xem được mốc nhưng không thể tiếp nhận", async () => {
  hasPermission.mockImplementation((code) => code === "REQUIREMENT_SEARCH");
  vi.spyOn(apiClient, "get")
    .mockResolvedValueOnce(page)
    .mockResolvedValueOnce(detail);
  renderPage();
  expect(screen.queryByText("Đã tiếp nhận")).toBeNull();
  fireEvent.click(await screen.findByText("Kho hàng"));
  await screen.findByText("Sơ đồ lớp");
  expect(screen.queryByLabelText(/Ghi chú/)).toBeNull();
  expect(screen.queryByText("Tiếp nhận yêu cầu")).toBeNull();
});
it("chỉ có quyền tiếp nhận thì chỉ tải danh sách đã nhận", async () => {
  hasPermission.mockImplementation((code) => code === "REQUIREMENT_RECEIVE");
  const get = vi.spyOn(apiClient, "get").mockResolvedValue([reception]);
  renderPage();
  await screen.findByText("Hủy tiếp nhận");
  expect(get).toHaveBeenCalledTimes(1);
  expect(get).toHaveBeenCalledWith("/requirements/received");
  expect(screen.queryByText("Xem chi tiết")).toBeNull();
  expect(screen.queryByText("Tìm kiếm")).toBeNull();
});
it("đóng hộp thoại khi mất quyền tiếp nhận", async () => {
  vi.spyOn(apiClient, "get")
    .mockResolvedValueOnce(page)
    .mockResolvedValueOnce(detail)
    .mockResolvedValue(page);
  const post = vi.spyOn(apiClient, "post");
  const { rerender } = renderPage();
  fireEvent.click(await screen.findByText("Kho hàng"));
  fireEvent.click(await screen.findByText("Tiếp nhận yêu cầu"));
  expect(screen.getByRole("dialog")).toBeVisible();
  hasPermission.mockImplementation((code) => code === "REQUIREMENT_SEARCH");
  rerender(
    <ToastProvider>
      <RequirementsPage />
    </ToastProvider>
  );
  await screen.findByText("Kho hàng");
  expect(screen.queryByRole("dialog")).toBeNull();
  expect(post).not.toHaveBeenCalled();
});
it("thử lại khi không tải được danh sách", async () => {
  vi.spyOn(apiClient, "get")
    .mockRejectedValueOnce(new Error())
    .mockResolvedValueOnce(page);
  renderPage();
  fireEvent.click(await screen.findByText("Thử lại"));
  await screen.findByText("Kho hàng");
});
