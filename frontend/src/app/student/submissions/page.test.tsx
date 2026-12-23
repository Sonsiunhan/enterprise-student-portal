import { createHash, webcrypto } from "node:crypto";
import {
  cleanup,
  render,
  screen,
  fireEvent,
  within,
  waitFor,
  act,
} from "@testing-library/react";
import { vi, it, expect, afterEach, beforeEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Page from "./page";
import type { Group, Milestone, Submission } from "./model";
import { fileError } from "./storage";

const permission = vi.hoisted(() =>
  vi.fn((code: string) => ["GROUP_MANAGE", "SUBMISSION_MANAGE"].includes(code))
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    user: { id: 4, role: "STUDENT" },
    hasPermission: permission,
  }),
}));
beforeEach(() => vi.stubGlobal("crypto", webcrypto));
afterEach(() => {
  sessionStorage.clear();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  permission.mockReset();
});

const group: Group = {
  id: 2,
  assignmentTitle: "Kho hàng",
  classCode: "INT01",
  name: "Gió",
  leaderUserId: 4,
  status: "ACTIVE",
  groupLocked: true,
  members: [{ studentUserId: 4 }, { studentUserId: 5 }],
};
const m: Milestone = {
  milestoneId: 7,
  orderIndex: 1,
  title: "Đặc tả",
  deliverableDescription: "Biểu đồ lớp",
  dueAt: "2099-01-01T00:00:00Z",
  overdue: false,
  remainingSubmissions: 2,
  maxSubmissions: 2,
  submissionCount: 0,
  progressPercent: 40,
  progressNote: "Đang viết",
  progressStatus: "IN_PROGRESS",
  submissions: [],
};
const submitted: Submission = {
  id: 23,
  versionNumber: 1,
  fileId: 99,
  originalFilename: "Báo cáo.pdf",
  submittedAt: "2026-12-23T01:00:00Z",
  submittedByName: "An",
  note: "Hoàn tất",
  sizeBytes: 123,
  idempotencyKey: "old",
};
const next: Milestone = {
  ...m,
  progressPercent: 100,
  progressStatus: "SUBMITTED",
  submissionCount: 1,
  remainingSubmissions: 1,
  submissions: [submitted],
};
const ticket = {
  uploadUrl: "https://storage.example/put?signature=123",
  objectKey: "sub/key",
  contentType: "application/pdf",
};
const content = "%PDF-test";
function pdf() {
  const file = new File([content], "Báo cáo.pdf", { type: "application/pdf" });
  Object.defineProperty(file, "arrayBuffer", {
    value: async () => new TextEncoder().encode(content).buffer,
  });
  return file;
}
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
const change = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
async function setup(row = m, g = group) {
  const get = vi.spyOn(apiClient, "get").mockImplementation(async (path) => {
    if (path === "/groups/my") return [g];
    if (path === "/groups/2") return g;
    if (path === "/groups/2/milestones") return [row];
    throw new Error(path);
  });
  render(<Page />);
  await screen.findByText(/INT01/);
  change("Lớp học phần · Bài tập · Nhóm", "2");
  await screen.findByText("Biểu đồ lớp");
  return get;
}
function transport() {
  const put = vi.fn().mockResolvedValue({ ok: true });
  vi.stubGlobal("fetch", put);
  const post = vi
    .spyOn(apiClient, "post")
    .mockResolvedValueOnce(ticket)
    .mockResolvedValueOnce({ id: 99 });
  return { post, put };
}
function select(file = pdf()) {
  fireEvent.change(screen.getByLabelText(/Tệp sản phẩm/), {
    target: { files: [file] },
  });
}
it("tải, lỗi mạng, thử lại và danh sách rỗng", async () => {
  vi.spyOn(apiClient, "get")
    .mockRejectedValueOnce(new Error())
    .mockResolvedValue([]);
  render(<Page />);
  expect(screen.getByLabelText("Đang tải")).toBeVisible();
  fireEvent.click(await screen.findByText("Thử lại"));
  await screen.findByText(/chưa tham gia nhóm/);
});
it("không hiển thị kết quả nhóm cũ khi chuyển nhóm", async () => {
  const old = Promise.withResolvers<Milestone[]>();
  vi.spyOn(apiClient, "get")
    .mockResolvedValueOnce([group, { ...group, id: 3, name: "Mây" }])
    .mockReturnValueOnce(old.promise)
    .mockResolvedValueOnce([{ ...m, title: "Mốc mới" }]);
  render(<Page />);
  await screen.findByText(/INT01.*Mây/);
  change("Lớp học phần · Bài tập · Nhóm", "2");
  change("Lớp học phần · Bài tập · Nhóm", "3");
  await screen.findByText(/Mốc mới/);
  await act(async () => old.resolve([m]));
  expect(screen.queryByText(/Đặc tả/)).toBeNull();
});
it("nhóm chưa có mốc", async () => {
  vi.spyOn(apiClient, "get")
    .mockResolvedValueOnce([group])
    .mockResolvedValueOnce([]);
  render(<Page />);
  await screen.findByText(/INT01/);
  change("Lớp học phần · Bài tập · Nhóm", "2");
  await screen.findByText("Bài tập chưa có mốc thực hiện");
});
it("thành viên cập nhật sau hạn nhưng không được nộp", async () => {
  const patch = vi.spyOn(apiClient, "patch").mockResolvedValue({});
  const get = await setup(
    { ...m, overdue: true, progressStatus: "OVERDUE" },
    { ...group, leaderUserId: 5 }
  );
  expect(screen.queryByText("Nộp sản phẩm")).toBeNull();
  click("Cập nhật tiến độ");
  for (const value of ["", "-1", "101", "5.5"]) {
    change("Tiến độ (%)", value);
    click("Lưu tiến độ");
    expect(screen.getByText(/Nhập số nguyên/)).toBeVisible();
  }
  change("Tiến độ (%)", "0");
  change("Ghi chú tiến độ", "x".repeat(2001));
  click("Lưu tiến độ");
  expect(patch).not.toHaveBeenCalled();
  change("Ghi chú tiến độ", " Kiểm tra ");
  get
    .mockResolvedValueOnce([group])
    .mockResolvedValueOnce([{ ...m, progressPercent: 0 }]);
  click("Lưu tiến độ");
  await screen.findByText("0%");
  expect(patch).toHaveBeenCalledWith("/milestones/7/progress", {
    progressPercent: 0,
    note: "Kiểm tra",
  });
});
it("không cho thành viên nộp ngay cả khi còn hạn", async () => {
  await setup(m, { ...group, leaderUserId: 5 });
  expect(screen.getByText(/Chỉ trưởng nhóm/)).toBeVisible();
  expect(screen.queryByText("Nộp sản phẩm")).toBeNull();
});
it("quyền xem không cho ghi", async () => {
  permission.mockImplementation((code) =>
    ["GROUP_MANAGE", "EVALUATION_VIEW"].includes(code)
  );
  await setup();
  expect(screen.queryByText("Cập nhật tiến độ")).toBeNull();
  expect(screen.queryByText("Nộp sản phẩm")).toBeNull();
});
it("thiếu GROUP_MANAGE không gọi API", () => {
  permission.mockImplementation((code) => code === "SUBMISSION_MANAGE");
  const get = vi.spyOn(apiClient, "get");
  render(<Page />);
  expect(get).not.toHaveBeenCalled();
});
it.each([
  { overdue: true },
  { remainingSubmissions: 0 },
  { dueAt: "2000-01-01" },
])("khóa nộp khi %o", async (flags) => {
  await setup({ ...next, ...flags });
  expect(screen.queryByText("Nộp phiên bản mới")).toBeNull();
});
it("bản tiếp theo vẫn mở khi khóa nhóm và tải đúng tệp cũ", async () => {
  const get = await setup(next);
  expect(screen.getByText("Nộp phiên bản mới")).toBeEnabled();
  expect(screen.getByText("v1")).toBeVisible();
  const anchor = vi
    .spyOn(HTMLAnchorElement.prototype, "click")
    .mockImplementation(() => {});
  get.mockResolvedValueOnce({
    downloadUrl: "https://storage.example/report",
    originalFilename: "a.pdf",
  });
  click("Tải tệp");
  await waitFor(() => expect(anchor).toHaveBeenCalledOnce());
  expect(get).toHaveBeenLastCalledWith("/files/99/download-url");
});
it("chặn tệp thiếu, rỗng, quá lớn, sai đuôi, sai MIME và ghi chú dài", async () => {
  const post = vi.spyOn(apiClient, "post");
  await setup();
  click("Nộp sản phẩm");
  click("Nộp bài");
  expect(screen.getByText("Chọn tệp sản phẩm.")).toBeVisible();
  const big = pdf();
  Object.defineProperty(big, "size", { value: 50 * 1024 * 1024 + 1 });
  for (const file of [
    new File([], "a.pdf"),
    big,
    new File(["x"], "a.exe"),
    new File(["x"], "a.pdf", { type: "application/zip" }),
  ]) {
    select(file);
    click("Nộp bài");
    expect(screen.getByText(fileError(file))).toBeVisible();
  }
  select();
  change("Ghi chú bài nộp", "a".repeat(2001));
  click("Nộp bài");
  expect(post).not.toHaveBeenCalled();
});
it.each([
  ["zip", "application/x-zip-compressed"],
  ["docx", "application/zip"],
  [
    "DOCX",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  ],
])("chấp nhận %s %s", (ext, type) => {
  expect(fileError(new File(["test"], "file." + ext, { type }))).toBe("");
});
it("kiểm tra lại trưởng nhóm trước khi tải", async () => {
  const get = await setup();
  const { post } = transport();
  get.mockResolvedValueOnce({ ...group, leaderUserId: 5 });
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByText(/không còn là trưởng nhóm/);
  expect(post).not.toHaveBeenCalled();
});
it("gửi tệp gốc, SHA-256 thật, chống bấm đúp và đồng bộ dữ liệu", async () => {
  const get = await setup();
  const { put, post } = transport();
  const response = Promise.withResolvers<Submission>();
  post.mockReturnValueOnce(response.promise);
  const file = pdf();
  click("Nộp sản phẩm");
  select(file);
  change("Ghi chú bài nộp", " Hoàn tất ");
  click("Nộp bài");
  click("Nộp bài");
  await waitFor(() => expect(post).toHaveBeenCalledTimes(3));
  expect(post).toHaveBeenNthCalledWith(1, "/files/presign-upload", {
    originalFilename: file.name,
    sizeBytes: file.size,
    contentType: file.type,
    purpose: "SUBMISSION",
  });
  expect(put).toHaveBeenCalledExactlyOnceWith(ticket.uploadUrl, {
    method: "PUT",
    headers: { "Content-Type": ticket.contentType },
    body: file,
    credentials: "omit",
  });
  expect(put.mock.invocationCallOrder[0]).toBeGreaterThan(
    post.mock.invocationCallOrder[0]
  );
  expect(put.mock.invocationCallOrder[0]).toBeLessThan(
    post.mock.invocationCallOrder[1]
  );
  expect(post).toHaveBeenNthCalledWith(2, "/files/confirm-upload", {
    originalFilename: file.name,
    contentType: file.type,
    objectKey: ticket.objectKey,
    sha256Hash: createHash("sha256").update(content).digest("hex"),
    purpose: "SUBMISSION",
  });
  expect(post).toHaveBeenNthCalledWith(3, "/milestones/7/submissions", {
    fileId: 99,
    note: "Hoàn tất",
    idempotencyKey: expect.any(String),
  });
  get.mockResolvedValueOnce([group]).mockResolvedValueOnce([next]);
  response.resolve(submitted);
  await screen.findByText("v1");
  expect(screen.getByText("100%")).toBeVisible();
  expect(screen.getByText(/Còn 1 lượt/)).toBeVisible();
  expect(screen.getByText("Đã nộp bài")).toBeVisible();
});
it.each(["PUT", "confirm"])("dừng khi %s thất bại", async (stage) => {
  await setup();
  const { put, post } = transport();
  if (stage === "PUT") put.mockResolvedValueOnce({ ok: false, status: 403 });
  else
    post
      .mockReset()
      .mockResolvedValueOnce(ticket)
      .mockRejectedValueOnce(new ApiClientError(400, "BAD", "Tệp lỗi"));
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByRole("alert");
  expect(post).toHaveBeenCalledTimes(stage === "PUT" ? 1 : 2);
});
it("thử lại chỉ gửi POST cuối với cùng fileId và khóa", async () => {
  await setup();
  const { put, post } = transport();
  post.mockRejectedValueOnce(new Error()).mockResolvedValueOnce(submitted);
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByRole("alert");
  fireEvent.click(
    within(screen.getByRole("dialog")).getByText("Thử lại bước nộp")
  );
  await screen.findByText("Đã nộp phiên bản v1.");
  await screen.findByText("Biểu đồ lớp");
  expect(put).toHaveBeenCalledOnce();
  expect(post.mock.calls[3]).toEqual(post.mock.calls[2]);
});
it("khôi phục lần nộp đã xác nhận sau khi mở lại trang", async () => {
  const get = await setup();
  const { post, put } = transport();
  post.mockRejectedValueOnce(new Error()).mockResolvedValueOnce(submitted);
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByRole("alert");
  cleanup();
  render(<Page />);
  await screen.findByText(/INT01/);
  change("Lớp học phần · Bài tập · Nhóm", "2");
  fireEvent.click(await screen.findByText("Thử lại bước nộp"));
  fireEvent.click(
    within(screen.getByRole("dialog")).getByText("Thử lại bước nộp")
  );
  await screen.findByText("Đã nộp phiên bản v1.");
  await screen.findByText("Biểu đồ lớp");
  expect(get).toHaveBeenCalledWith("/groups/2");
  expect(put).toHaveBeenCalledOnce();
  expect(post.mock.calls[3]).toEqual(post.mock.calls[2]);
});
it("nhận ra phiên bản đã ghi nhận khi phản hồi cuối bị mất và hết lượt", async () => {
  const get = await setup();
  const { post, put } = transport();
  post.mockRejectedValueOnce(new Error());
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByRole("alert");
  const saved = {
    ...submitted,
    ...(post.mock.calls[2][1] as object),
    versionNumber: 2,
  };
  const latest = {
    ...next,
    remainingSubmissions: 0,
    submissionCount: 2,
    submissions: [saved],
  };
  get
    .mockResolvedValueOnce(group)
    .mockResolvedValueOnce([latest])
    .mockResolvedValueOnce([group])
    .mockResolvedValueOnce([latest]);
  fireEvent.click(
    within(screen.getByRole("dialog")).getByText("Thử lại bước nộp")
  );
  await screen.findByText("v2");
  expect(screen.getByText("Đã hết lượt nộp.")).toBeVisible();
  expect(post).toHaveBeenCalledTimes(3);
  expect(put).toHaveBeenCalledOnce();
});
it("tạo khóa mới khi thay tệp đã xác nhận", async () => {
  await setup();
  const { post } = transport();
  post
    .mockRejectedValueOnce(new Error())
    .mockResolvedValueOnce(ticket)
    .mockResolvedValueOnce({ id: 101 })
    .mockResolvedValueOnce({ ...submitted, fileId: 101 });
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  await screen.findByRole("alert");
  click("Chọn tệp khác");
  const replacement = pdf();
  Object.defineProperty(replacement, "name", { value: "Thay thế.pdf" });
  select(replacement);
  click("Nộp bài");
  await screen.findByText("Đã nộp phiên bản v1.");
  await screen.findByText("Biểu đồ lớp");
  const original = post.mock.calls[2][1] as { idempotencyKey: string };
  expect(post.mock.calls[5][1]).toMatchObject({
    fileId: 101,
    idempotencyKey: expect.not.stringMatching(original.idempotencyKey),
  });
});
it("lỗi tải lại không gửi lại bài", async () => {
  const get = await setup();
  const { post } = transport();
  post.mockImplementationOnce(async () => {
    get.mockRejectedValueOnce(new Error());
    return submitted;
  });
  click("Nộp sản phẩm");
  select();
  click("Nộp bài");
  fireEvent.click(await screen.findByText("Thử lại"));
  await screen.findByText("Biểu đồ lớp");
  expect(post).toHaveBeenCalledTimes(3);
});
it.each([400, 401, 403, 404, 409, 413])(
  "thông báo lỗi API %i",
  async (status) => {
    vi.spyOn(apiClient, "get").mockRejectedValue(
      new ApiClientError(status, "ERROR", "Lỗi nghiệp vụ")
    );
    render(<Page />);
    expect(await screen.findByRole("alert")).toHaveTextContent(
      status === 401
        ? /hết hạn/
        : status === 413
          ? /dung lượng/
          : /Lỗi nghiệp vụ/
    );
  }
);
