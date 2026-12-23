import {
  act,
  render,
  screen,
  fireEvent,
  waitFor,
} from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Page from "./page";
import { acceptanceByGroup, exportGrades } from "./report";
import type { Assignment } from "./model";

const hasPermission = vi.hoisted(() =>
  vi.fn((p: string) => ["ASSIGNMENT_MANAGE", "ACADEMIC_GRADING"].includes(p))
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({ hasPermission }),
}));
afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  hasPermission.mockReset();
});
const m = {
  id: 12,
  orderIndex: 1,
  title: "Đặc tả",
  dueAt: "2098-05-01T12:00:00Z",
  maxSubmissions: 3,
  deliverableDescription: "Sơ đồ",
  sourceMilestoneId: 7,
};
const other = { ...m, id: 13, orderIndex: 2, title: "Demo" };
const task: Assignment = {
  id: 8,
  title: "Kho",
  instructions: null,
  status: "ACTIVE",
  minGroupSize: 2,
  maxGroupSize: 5,
  maxSubmissionsPerMilestone: 3,
  milestones: [m, other],
};
const submission = {
  id: 33,
  fileId: 88,
  versionNumber: 2,
  originalFilename: "Bản mới.pdf",
  submittedAt: "2026-01-01T00:00:00Z",
  submittedByName: "An",
  note: null,
};
const draft = {
  id: 65,
  submissionId: 33,
  score: 8.75,
  comment: "Tốt",
  published: false,
  publishedAt: null,
};
const group = {
  groupId: 18,
  groupName: "Nhóm A",
  progress: { progressPercent: 80, status: "SUBMITTED", note: "Hoàn tất" },
  submissions: [
    { submission, grade: null },
    {
      submission: {
        ...submission,
        id: 22,
        versionNumber: 1,
        originalFilename: "Cũ.zip",
      },
      grade: { ...draft, id: 60, submissionId: 22, published: true },
    },
  ],
};
const change = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
async function load(
  data: unknown = [
    group,
    { groupId: 20, groupName: "Nhóm B", progress: null, submissions: [] },
  ],
  assignment = task
) {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([
      { id: 4, classCode: "INT", courseName: "OOAD", semester: "1" },
    ])
    .mockResolvedValueOnce([assignment])
    .mockResolvedValueOnce(data);
  render(<Page />);
  await screen.findByLabelText("Lớp học phần");
  change("Lớp học phần", "4");
  await screen.findByLabelText("Bài tập");
  change("Bài tập", "8");
  await act(async () => {
    change("Mốc dự án", "12");
  });
  return get;
}
it("lọc đúng lớp, bài tập, mốc và hiển thị nhóm chưa nộp", async () => {
  const get = await load();
  await screen.findByText("Nhóm A");
  expect(screen.getByText("80%")).toBeVisible();
  expect(screen.getByText("Chưa nộp")).toBeVisible();
  expect(get.mock.calls.map((c) => c[0])).toEqual([
    "/lecturer/classes",
    "/lecturer/assignments?courseClassId=4",
    "/lecturer/milestones/12/submissions",
  ]);
  change("Lớp học phần", "");
  expect(screen.queryByText("Nhóm A")).toBeNull();
});
it("từ chối truy cập lớp khi thiếu quyền", () => {
  hasPermission.mockReturnValue(false);
  const get = vi.spyOn(apiClient, "get");
  render(<Page />);
  expect(get).not.toHaveBeenCalled();
  expect(screen.getByText(/không có quyền/)).toBeVisible();
});
it("không tải bài nộp và ẩn xuất điểm nếu thiếu quyền chấm", async () => {
  hasPermission.mockImplementation((p) => p === "ASSIGNMENT_MANAGE");
  const get = await load();
  expect(get).toHaveBeenCalledTimes(2);
  expect(screen.queryByText("Xuất CSV")).toBeNull();
  expect(screen.getByText("Gia hạn mốc")).toBeEnabled();
});
it("xử lý nhóm rỗng, lỗi và thử lại", async () => {
  const get = await load([]);
  await screen.findByText("Chưa có nhóm hoạt động");
  get.mockRejectedValueOnce(new Error()).mockResolvedValueOnce([group]);
  click("Làm mới");
  fireEvent.click(await screen.findByText("Thử lại"));
  await screen.findByText("Nhóm A");
});
it("xem phiên bản cũ và khóa điểm đã công bố", async () => {
  await load();
  fireEvent.click(await screen.findByText("Xem bài nộp"));
  change("Lịch sử bài nộp", "1");
  expect(screen.getByText("Cũ.zip")).toBeVisible();
  expect(screen.getByLabelText("Điểm học thuật")).toBeDisabled();
  expect(screen.queryByText("Lưu nháp")).toBeNull();
});
it("tải tệp bằng liên kết ký sẵn đúng fileId", async () => {
  const get = await load();
  get.mockResolvedValueOnce({ downloadUrl: "https://storage.example/file" });
  const download = vi
    .spyOn(HTMLAnchorElement.prototype, "click")
    .mockImplementation(() => {});
  fireEvent.click(await screen.findByText("Xem bài nộp"));
  click("Tải tệp");
  await waitFor(() => expect(download).toHaveBeenCalledOnce());
  expect(get).toHaveBeenLastCalledWith("/files/88/download-url");
});
it("kiểm tra điểm, lưu nháp, hủy xác nhận rồi công bố đúng đánh giá", async () => {
  const post = vi.spyOn(apiClient, "post").mockResolvedValue(draft);
  const patch = vi
    .spyOn(apiClient, "patch")
    .mockResolvedValue({ ...draft, published: true });
  await load();
  fireEvent.click(await screen.findByText("Xem bài nộp"));
  for (const value of ["", "-1", "11", "8.123"]) {
    change("Điểm học thuật", value);
    click("Lưu nháp");
    expect(screen.getByText(/Nhập điểm từ/)).toBeVisible();
  }
  expect(post).not.toHaveBeenCalled();
  change("Điểm học thuật", "8.75");
  change("Nhận xét học thuật", " Tốt ");
  click("Lưu nháp");
  await screen.findByText("Đã lưu nháp.");
  expect(post).toHaveBeenCalledWith("/lecturer/submissions/33/grade", {
    score: 8.75,
    comment: "Tốt",
  });
  change("Nhận xét học thuật", "Khác");
  expect(screen.getByText("Công bố điểm")).toBeDisabled();
  change("Nhận xét học thuật", "Tốt");
  click("Công bố điểm");
  click("Hủy bỏ");
  expect(patch).not.toHaveBeenCalled();
  click("Công bố điểm");
  click("Xác nhận");
  await screen.findByText("Đã công bố điểm.");
  expect(patch).toHaveBeenCalledWith("/lecturer/evaluations/65/publish");
  expect(screen.getByLabelText("Điểm học thuật")).toBeDisabled();
});
it.each(["0", "10"])(
  "cho phép điểm %s và giữ dữ liệu khi API từ chối",
  async (value) => {
    const post = vi
      .spyOn(apiClient, "post")
      .mockRejectedValue(new ApiClientError(409, "CONFLICT", "Điểm đã khóa"));
    await load();
    fireEvent.click(await screen.findByText("Xem bài nộp"));
    change("Điểm học thuật", value);
    click("Lưu nháp");
    await screen.findByText("Điểm đã khóa");
    expect(post).toHaveBeenCalledWith("/lecturer/submissions/33/grade", {
      score: Number(value),
      comment: null,
    });
    expect(screen.getByLabelText("Điểm học thuật")).toHaveValue(Number(value));
  }
);
it("gia hạn phải sau hạn cũ, gửi thời gian UTC và lý do", async () => {
  const patch = vi
    .spyOn(apiClient, "patch")
    .mockResolvedValue({ ...m, dueAt: "2099-01-01T00:00:00Z" });
  await load();
  await screen.findByText("Nhóm A");
  click("Gia hạn mốc");
  change("Hạn nộp mới", "2097-01-01T00:00");
  click("Lưu thay đổi");
  expect(patch).not.toHaveBeenCalled();
  change("Hạn nộp mới", "2099-01-01T00:00");
  change("Lý do gia hạn", "Ôn tập");
  click("Lưu thay đổi");
  await screen.findByText("Đã gia hạn mốc.");
  expect(patch).toHaveBeenCalledWith("/lecturer/milestones/12/deadline", {
    newDueAt: new Date("2099-01-01T00:00").toISOString(),
    reason: "Ôn tập",
  });
});
it("giữ nguyên các mốc khác khi đổi lượt nộp", async () => {
  const get = await load();
  get.mockResolvedValueOnce({ ...task, title: "Kho mới" });
  const put = vi.spyOn(apiClient, "put").mockResolvedValue({
    ...task,
    milestones: [{ ...m, maxSubmissions: 6 }, other],
  });
  await screen.findByText("Nhóm A");
  click("Điều chỉnh lượt nộp");
  change("Lượt nộp tối đa", "0");
  click("Lưu thay đổi");
  expect(put).not.toHaveBeenCalled();
  change("Lượt nộp tối đa", "6");
  click("Lưu thay đổi");
  await screen.findByText("Đã cập nhật lượt nộp.");
  expect(get).toHaveBeenLastCalledWith("/lecturer/assignments/8");
  expect(put).toHaveBeenCalledWith(
    "/lecturer/assignments/8",
    expect.objectContaining({
      title: "Kho mới",
      milestones: [
        expect.objectContaining({ maxSubmissions: 6 }),
        expect.objectContaining({ title: "Demo", maxSubmissions: 3 }),
      ],
    })
  );
});
it("ẩn gia hạn và lượt nộp khi bài tập đã kết thúc", async () => {
  await load([group], { ...task, status: "COMPLETED" });
  await screen.findByText("Nhóm A");
  expect(screen.queryByText("Gia hạn mốc")).toBeNull();
  expect(screen.queryByText("Điều chỉnh lượt nộp")).toBeNull();
});
it("tra cứu trạng thái nghiệm thu bản mới nhất qua CSV của giảng viên", async () => {
  const fetcher = vi.fn().mockResolvedValue({
    ok: true,
    text: async () =>
      "Group ID,M1 (Đặc tả) - Enterprise Acceptance\r\n18,APPROVED",
  });
  vi.stubGlobal("fetch", fetcher);
  await load();
  click("Tra cứu nghiệm thu");
  await screen.findByText("Đạt nghiệm thu");
  expect(fetcher).toHaveBeenCalledWith(
    expect.stringContaining("/lecturer/assignments/8/grades/export?format=CSV"),
    expect.anything()
  );
});
it("ghép nghiệm thu theo mã nhóm và tiêu đề cột mốc", () => {
  const data =
    '\uFEFFGroup ID,Group Name,M1 (Đặc tả) - Enterprise Acceptance\r\n18,"A, ""B""\nC",NEEDS_REVISION\r\n20,D,APPROVED\r\n';
  expect(acceptanceByGroup(data, m).get(18)).toBe("Cần chỉnh sửa");
  expect(acceptanceByGroup(data, m).get(20)).toBe("Đạt nghiệm thu");
});
it.each(["CSV", "XLSX"] as const)(
  "xuất %s bằng API nhị phân",
  async (format) => {
    const fetcher = vi
      .fn()
      .mockResolvedValue({ ok: true, blob: async () => new Blob(["data"]) });
    vi.stubGlobal("fetch", fetcher);
    vi.stubGlobal("URL", {
      createObjectURL: () => "blob:data",
      revokeObjectURL: vi.fn(),
    });
    const save = vi
      .spyOn(HTMLAnchorElement.prototype, "click")
      .mockImplementation(() => {});
    await exportGrades(8, format);
    expect(fetcher).toHaveBeenCalledWith(
      expect.stringContaining(
        "/lecturer/assignments/8/grades/export?format=" + format
      ),
      expect.anything()
    );
    expect(save).toHaveBeenCalledOnce();
  }
);
