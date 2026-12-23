import { act, render, screen, fireEvent, within } from "@testing-library/react";
import { it, vi, expect, afterEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Page from "./page";
import { visibleResults } from "./model";

const auth = vi.hoisted(() => ({
  user: { role: "STUDENT", id: 10 },
  hasPermission: vi.fn((p: string) =>
    ["GROUP_MANAGE", "EVALUATION_VIEW"].includes(p)
  ),
}));
vi.mock("@/contexts/auth-context", () => ({ useAuth: () => auth }));
afterEach(() => {
  vi.restoreAllMocks();
  auth.hasPermission.mockReset();
  auth.user.role = "STUDENT";
});
const group = {
  id: 5,
  name: "Nhóm A",
  assignmentTitle: "Kho hàng",
  classCode: "INT01",
  status: "ACTIVE",
  members: [{ studentUserId: 10 }],
};
const other = {
  ...group,
  id: 6,
  name: "Nhóm B",
  assignmentTitle: "Thư viện",
  classCode: "INT02",
};
const grade = {
  submissionId: 80,
  versionNumber: 1,
  score: 8.5,
  comment: "Phân tích tốt",
  published: true,
  publishedAt: "2026-05-02T12:00:00Z",
};
const acceptance = {
  submissionId: 80,
  versionNumber: 1,
  status: "APPROVED" as const,
  feedback: "Đạt yêu cầu doanh nghiệp",
  evaluatedAt: "2026-05-03T12:00:00Z",
};
const row = {
  milestone: { id: 9, title: "Thiết kế", orderIndex: 1 },
  academicResults: [grade],
  acceptanceResults: [acceptance],
};
const empty = {
  milestone: { id: 12, title: "Triển khai", orderIndex: 2 },
  academicResults: [],
  acceptanceResults: [],
};
function setup(data: unknown) {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([group])
    .mockResolvedValueOnce(data);
  render(<Page />);
  return get;
}
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
it("hiển thị đúng nhóm, hai loại đánh giá và mốc chưa có kết quả", async () => {
  const get = setup([row, empty]);
  expect(screen.getByLabelText("Đang tải")).toBeVisible();
  const first = within(await screen.findByRole("region", { name: "Thiết kế" }));
  expect(get.mock.calls.map((c) => c[0])).toEqual([
    "/groups/my",
    "/student/groups/5/evaluations",
  ]);
  expect(screen.getByRole("option")).toHaveTextContent(
    "INT01 · Kho hàng · Nhóm A"
  );
  expect(first.getByText("8,5")).toBeVisible();
  for (const text of [
    "Phân tích tốt",
    "Đạt yêu cầu doanh nghiệp",
    "Đạt nghiệm thu",
    "Đã công bố điểm",
    "Phiên bản 1",
  ])
    expect(first.getByText(text)).toBeVisible();
  expect(first.getByText(/Công bố ·/)).toBeVisible();
  expect(first.getByText(/Đánh giá ·/)).toBeVisible();
  const second = within(screen.getByRole("region", { name: "Triển khai" }));
  expect(second.getByText("Chưa công bố điểm")).toBeVisible();
  expect(second.getByText("Chưa nghiệm thu")).toBeVisible();
  expect(second.queryByText(grade.comment)).toBeNull();
  expect(screen.queryByRole("textbox")).toBeNull();
  expect(screen.getAllByRole("button").map((el) => el.textContent)).toEqual([
    "Làm mới",
    "Xem thông tin tệp",
  ]);
});
it.each([false, null, undefined, "true", 1])(
  "không lộ điểm và nhận xét nếu published là %s",
  async (published) => {
    setup([
      {
        ...row,
        academicResults: [
          { ...grade, published, score: 9.25, comment: "Bản nháp kín" },
        ],
      },
    ]);
    await screen.findByText("Chưa công bố điểm");
    expect(screen.getByText(acceptance.feedback)).toBeVisible();
    expect(screen.queryByText(/9,25|Bản nháp kín|Công bố ·/)).toBeNull();
  }
);
it("loại cả số phiên bản chỉ có điểm nháp", () => {
  expect(
    visibleResults([
      {
        ...row,
        academicResults: [{ ...grade, published: false }],
        acceptanceResults: [],
      },
    ])[0].versions
  ).toEqual([]);
});
it("điểm 0 đã công bố và chưa nghiệm thu", async () => {
  setup([
    {
      ...row,
      academicResults: [{ ...grade, score: 0 }],
      acceptanceResults: [],
    },
  ]);
  expect(await screen.findByText("0,0")).toBeVisible();
  expect(screen.getByText("Chưa nghiệm thu")).toBeVisible();
  expect(screen.queryByText("Chưa công bố điểm")).toBeNull();
});
it.each([null, undefined, 11, -1])(
  "không chuyển điểm không hợp lệ %s thành 0",
  async (score) => {
    setup([{ ...row, academicResults: [{ ...grade, score }] }]);
    await screen.findByText("Chưa công bố điểm");
    expect(screen.queryByText("0,0")).toBeNull();
    expect(screen.queryByText(grade.comment)).toBeNull();
  }
);
it.each([
  ["NEEDS_REVISION", "Cần chỉnh sửa"],
  ["REJECTED", "Từ chối"],
])("dịch đúng trạng thái %s và tách hai phiên bản", async (status, label) => {
  setup([
    {
      ...row,
      acceptanceResults: [
        { ...acceptance, submissionId: 81, versionNumber: 2, status },
      ],
    },
  ]);
  const second = within(
    await screen.findByRole("article", { name: "Phiên bản 2" })
  );
  expect(second.getByText(label)).toBeVisible();
  expect(second.getByText("Chưa công bố điểm")).toBeVisible();
  expect(second.queryByText(grade.comment)).toBeNull();
  const first = within(screen.getByRole("article", { name: "Phiên bản 1" }));
  expect(first.getByText("Chưa nghiệm thu")).toBeVisible();
  expect(first.queryByText(acceptance.feedback)).toBeNull();
});
it("không tải nhóm không có sinh viên hiện tại", async () => {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([{ ...group, members: [{ studentUserId: 33 }] }]);
  render(<Page />);
  await screen.findByText("Bạn chưa tham gia nhóm nào");
  expect(get).toHaveBeenCalledTimes(1);
});
it.each(["GROUP_MANAGE", "EVALUATION_VIEW", "STUDENT"])(
  "thiếu %s thì không gọi API",
  (missing) => {
    if (missing === "STUDENT") auth.user.role = "LECTURER";
    else auth.hasPermission.mockImplementation((p) => p !== missing);
    const get = vi.spyOn(apiClient, "get");
    render(<Page />);
    expect(screen.getByText(/không có quyền/)).toBeVisible();
    expect(get).not.toHaveBeenCalled();
  }
);
it("bỏ qua kết quả nhóm cũ khi đổi nhóm nhanh", async () => {
  const slow = Promise.withResolvers<unknown>();
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([group, other])
    .mockReturnValueOnce(slow.promise)
    .mockResolvedValueOnce([empty]);
  render(<Page />);
  fireEvent.change(await screen.findByRole("combobox"), {
    target: { value: "6" },
  });
  await screen.findByText(/Mốc 2/);
  await act(async () => slow.resolve([row]));
  expect(screen.queryByText(grade.comment)).toBeNull();
  expect(get).toHaveBeenLastCalledWith("/student/groups/6/evaluations");
  expect(screen.getByText("Thư viện")).toBeVisible();
});
it("làm mới kết quả và kiểm tra lại thành viên", async () => {
  const get = setup([]);
  await screen.findByText("Nhóm chưa có kết quả đánh giá");
  get.mockResolvedValueOnce([group]).mockResolvedValueOnce([row]);
  click("Làm mới");
  await screen.findByText(grade.comment);
  expect(get).toHaveBeenCalledTimes(4);
});
it.each([401, 403, 404, 0])("lỗi %i và thử lại", async (status) => {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([group])
    .mockRejectedValueOnce(
      status ? new ApiClientError(status, "ERR", "Dữ liệu nội bộ") : new Error()
    );
  render(<Page />);
  await screen.findByRole("alert");
  expect(screen.queryByText("Dữ liệu nội bộ")).toBeNull();
  get.mockResolvedValueOnce([group]).mockResolvedValueOnce([row]);
  click("Thử lại");
  await screen.findByText(grade.comment);
});
it("chỉ hiện và tải tệp trùng nhóm, mốc, bài nộp và phiên bản", async () => {
  const get = setup([row]);
  await screen.findByText(grade.comment);
  const file = {
    id: 80,
    groupId: 5,
    assignmentMilestoneId: 9,
    versionNumber: 1,
    originalFilename: "Đúng.pdf",
    fileId: 50,
    submittedAt: "2026-05-01T12:00:00Z",
    sizeBytes: 1024,
  };
  const wrong = { ...file, originalFilename: "Sai.pdf" };
  get
    .mockResolvedValueOnce([
      {
        milestoneId: 9,
        submissions: [
          { ...wrong, groupId: 6 },
          { ...wrong, assignmentMilestoneId: 12 },
          { ...wrong, id: 99 },
          { ...wrong, versionNumber: 2 },
          file,
        ],
      },
    ])
    .mockResolvedValueOnce({ downloadUrl: "https://storage.example/doc" });
  const save = vi
    .spyOn(HTMLAnchorElement.prototype, "click")
    .mockImplementation(() => {});
  click("Xem thông tin tệp");
  await screen.findByText(file.originalFilename);
  expect(screen.queryByText("Sai.pdf")).toBeNull();
  expect(get).toHaveBeenLastCalledWith("/groups/5/milestones");
  await act(async () => click("Tải tệp"));
  expect(get).toHaveBeenLastCalledWith("/files/50/download-url");
  expect(save).toHaveBeenCalledOnce();
});
