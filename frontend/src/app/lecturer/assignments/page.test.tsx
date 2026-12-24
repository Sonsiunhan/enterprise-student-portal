import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Page from "./page";
import { endpoint, inherit, type Assignment } from "./model";

const hasPermission = vi.hoisted(() =>
  vi.fn((code: string) =>
    ["ASSIGNMENT_MANAGE", "REQUIREMENT_RECEIVE", "REQUIREMENT_SEARCH"].includes(
      code
    )
  )
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({ hasPermission }),
}));
afterEach(() => {
  vi.restoreAllMocks();
  hasPermission.mockReset();
});

const course = {
  id: 4,
  classCode: "INT01",
  courseName: "Thiết kế",
  semester: "2026",
};
const milestone = {
  title: "Đặc tả",
  dueAt: "2020-01-02T03:04:05Z",
  orderIndex: 1,
  deliverableDescription: "Biểu đồ",
  sourceMilestoneId: 66,
  maxSubmissions: 2,
};
const task: Assignment = {
  ...course,
  id: 17,
  courseClassId: 4,
  receptionId: 23,
  title: "Kho hàng",
  requirementTitle: "Quản lý kho",
  enterpriseName: "ABC",
  minGroupSize: 2,
  maxGroupSize: 5,
  maxSubmissionsPerMilestone: 3,
  instructions: null,
  groupLocked: false,
  hasSubmissions: false,
  status: "ACTIVE",
  milestones: [
    milestone,
    { ...milestone, orderIndex: 2, title: "Thiết kế mẫu" },
  ],
};
const source = {
  title: "Quản lý kho",
  overallDeadline: null,
  milestones: [{ ...milestone, id: 66, dueOffsetDays: 7 }],
};
function setup() {
  return vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce([
      course,
      { ...course, id: 5, classCode: "INT02" },
      { ...course, id: 6, classCode: "INT03" },
    ])
    .mockResolvedValueOnce([task]);
}
import { ToastProvider } from "@/contexts/toast-context";

const renderPage = () =>
  render(
    <ToastProvider>
      <Page />
    </ToastProvider>
  );
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
const change = (label: RegExp, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
async function open(item: Assignment = task) {
  const get = setup().mockResolvedValueOnce(item).mockResolvedValue([item]);
  renderPage();
  fireEvent.click(await screen.findByText(task.title));
  await screen.findByText("Mốc thực hiện");
  return get;
}
async function create() {
  const get = setup()
    .mockResolvedValueOnce([
      {
        receptionId: 23,
        requirementId: 9,
        companyName: "ABC",
        requirementTitle: source.title,
      },
    ])
    .mockResolvedValueOnce(source)
    .mockResolvedValue([task]);
  renderPage();
  await screen.findByText(task.title);
  click("+ Giao bài tập mới");
  fireEvent.click(await screen.findByRole("checkbox", { name: /INT01/ }));
  change(/Yêu cầu đã tiếp nhận/, "23");
  await screen.findByDisplayValue("Đặc tả");
  return get;
}
it("giao nhiều lớp, tiếp tục sau lỗi và chỉ thử lại lớp thất bại", async () => {
  const post = vi
    .spyOn(apiClient, "post")
    .mockResolvedValueOnce(task)
    .mockRejectedValueOnce(new ApiClientError(409, "CONFLICT", "Đã giao trùng"))
    .mockResolvedValue(task);
  await create();
  for (const name of [/INT02/, /INT03/])
    fireEvent.click(screen.getByRole("checkbox", { name }));
  click("Giao bài tập");
  await screen.findByText("Đã giao trùng");
  expect(screen.getAllByText(/Đã giao thành công/)).toHaveLength(2);
  expect(screen.getByText(/INT02.*Giao thất bại/)).toBeVisible();
  expect(screen.getByRole("checkbox", { name: /INT01/ })).toBeDisabled();
  click("Giao cho lớp chưa thành công (1)");
  await screen.findByText("Đã giao bài tập cho INT01, INT02, INT03.");
  expect(
    post.mock.calls.map(
      ([, body]) => (body as { courseClassId: number }).courseClassId
    )
  ).toEqual([4, 5, 6, 5]);
});
it("giao thành công cho hai lớp với cùng cấu hình", async () => {
  const post = vi.spyOn(apiClient, "post").mockResolvedValue(task);
  await create();
  fireEvent.click(screen.getByRole("checkbox", { name: /INT02/ }));
  click("Giao bài tập");
  await screen.findByText("Đã giao bài tập cho INT01, INT02.");
  expect(post).toHaveBeenCalledTimes(2);
  expect(post.mock.calls[1][1]).toEqual({
    ...(post.mock.calls[0][1] as object),
    courseClassId: 5,
  });
});
it("không gửi khi bỏ chọn tất cả lớp", async () => {
  const post = vi.spyOn(apiClient, "post");
  await create();
  fireEvent.click(screen.getByRole("checkbox", { name: /INT01/ }));
  expect(screen.getByText("Chọn ít nhất một lớp học phần.")).toBeVisible();
  expect(screen.getByRole("button", { name: "Giao bài tập" })).toBeDisabled();
  expect(post).not.toHaveBeenCalled();
});
it("giữ dữ liệu khi trùng bài, cho phép đổi lớp và thử lại", async () => {
  const post = vi
    .spyOn(apiClient, "post")
    .mockRejectedValueOnce(
      new ApiClientError(409, "CONFLICT", "Lớp đã có bài tập này")
    )
    .mockResolvedValueOnce(task);
  await create();
  change(/Tiêu đề bài tập/, "Bài thực hành");
  click("Giao bài tập");
  await screen.findByText("Lớp đã có bài tập này");
  expect(screen.getByDisplayValue("Bài thực hành")).toBeVisible();
  expect(screen.getByRole("checkbox", { name: /INT01/ })).toBeEnabled();
  click("Giao bài tập");
  await screen.findByText("Đã giao bài tập.");
  expect(post).toHaveBeenCalledTimes(2);
});
it("thêm mốc riêng, yêu cầu đủ dữ liệu và cho phép bỏ mốc mới", async () => {
  const post = vi.spyOn(apiClient, "post");
  await create();
  click("+ Thêm mốc");
  click("Giao bài tập");
  expect(screen.getByText(/Chọn hạn nộp/)).toBeVisible();
  expect(post).not.toHaveBeenCalled();
  click("Xóa mốc");
  expect(screen.queryByLabelText(/Tiêu đề mốc 2/)).toBeNull();
  expect(screen.getByDisplayValue("Đặc tả")).toBeVisible();
});
it("lọc lớp và trạng thái, hiển thị danh sách rỗng", async () => {
  const get = setup().mockResolvedValue([]);
  render(<Page />);
  await screen.findByText(task.title);
  change(/Lớp học phần/, "4");
  change(/Trạng thái/, "CANCELLED");
  await screen.findByText("Chưa có bài tập phù hợp");
  expect(get).toHaveBeenLastCalledWith(
    endpoint + "?courseClassId=4&status=CANCELLED"
  );
});
it("kế thừa mốc và gửi đúng mã tiếp nhận, chặn gửi trùng", async () => {
  const pending = Promise.withResolvers<Assignment>();
  const post = vi.spyOn(apiClient, "post").mockReturnValue(pending.promise);
  const get = await create();
  expect(get.mock.calls.map((c) => c[0])).toEqual([
    "/lecturer/classes",
    endpoint,
    "/requirements/received",
    "/requirements/9",
  ]);
  change(/Hướng dẫn/, " Bản trình bày ");
  change(/Hạn nộp/, "2099-10-10T12:30");
  change(/Mô tả sản phẩm/, "Bản vẽ");
  change(/Lượt nộp tối đa riêng/, "5");
  click("Giao bài tập");
  click("Giao bài tập");
  expect(post).toHaveBeenCalledTimes(1);
  expect(post).toHaveBeenCalledWith(endpoint, {
    courseClassId: 4,
    receptionId: 23,
    title: source.title,
    instructions: "Bản trình bày",
    minGroupSize: 1,
    maxGroupSize: 5,
    maxSubmissionsPerMilestone: 3,
    milestones: [
      {
        ...milestone,
        dueAt: new Date("2099-10-10T12:30").toISOString(),
        deliverableDescription: "Bản vẽ",
        maxSubmissions: 5,
      },
    ],
  });
  pending.resolve(task);
  await screen.findByText("Đã giao bài tập.");
});
it("chặn nhóm sai, tiêu đề trống, lượt nộp sai và hạn quá khứ", async () => {
  const post = vi.spyOn(apiClient, "post");
  await create();
  change(/Tiêu đề bài tập/, " ");
  change(/Thành viên tối thiểu/, "10");
  change(/Lượt nộp tối đa mỗi mốc/, "0");
  change(/Hạn nộp/, "2020-01-01T12:00");
  click("Giao bài tập");
  for (const label of [
    /Nhập tiêu đề/,
    /Số tối đa/,
    /Nhập số nguyên/,
    /trong tương lai/,
  ])
    expect(screen.getByText(label)).toBeVisible();
  expect(post).not.toHaveBeenCalled();
});
it("chặn cả sửa và hủy sau khi nộp", async () => {
  await open({ ...task, hasSubmissions: true });
  expect(screen.queryByText("Cập nhật bài tập")).toBeNull();
  expect(screen.queryByText("Hủy bài tập")).toBeNull();
  expect(screen.getByText(/Đã có nhóm nộp bài/)).toBeVisible();
});
it("kiểm tra lại nếu nhóm vừa nộp trong khi sửa", async () => {
  const put = vi.spyOn(apiClient, "put");
  const get = await open();
  get.mockResolvedValueOnce({ ...task, hasSubmissions: true });
  click("Cập nhật bài tập");
  click("Lưu thay đổi");
  await screen.findByText(/Không thể cập nhật vì đã có nhóm nộp bài/);
  expect(put).not.toHaveBeenCalled();
});
it("cập nhật trước khi nộp, giữ quy mô khóa và hạn cũ", async () => {
  const put = vi.spyOn(apiClient, "put").mockResolvedValue(task);
  const locked = { ...task, groupLocked: true };
  const get = await open(locked);
  get.mockResolvedValueOnce(locked);
  click("Cập nhật bài tập");
  expect(screen.getByLabelText(/Thành viên tối thiểu/)).toHaveAttribute(
    "readonly"
  );
  expect(screen.getByText("Xóa mốc")).toBeVisible();
  change(/Tiêu đề bài tập/, "Mới");
  click("Lưu thay đổi");
  await screen.findByText("Đã cập nhật bài tập.");
  expect(put).toHaveBeenCalledWith(endpoint + "/17", {
    title: "Mới",
    instructions: null,
    minGroupSize: 2,
    maxGroupSize: 5,
    maxSubmissionsPerMilestone: 3,
    milestones: task.milestones,
  });
});
it("không cho sửa hoặc hủy bài đã hủy", async () => {
  await open({ ...task, status: "CANCELLED" });
  expect(screen.queryByText("Cập nhật bài tập")).toBeNull();
  expect(screen.queryByText("Hủy bài tập")).toBeNull();
});
it.each([false, true])(
  "chỉ hủy sau xác nhận, xung đột %s",
  async (conflict) => {
    const remove = vi.spyOn(apiClient, "delete");
    if (conflict)
      remove.mockRejectedValue(
        new ApiClientError(409, "CONFLICT", "Đã có bài nộp")
      );
    else remove.mockResolvedValue(task);
    await open();
    click("Hủy bài tập");
    click("Hủy bỏ");
    expect(remove).not.toHaveBeenCalled();
    click("Hủy bài tập");
    click("Xác nhận");
    await screen.findByText(conflict ? "Đã có bài nộp" : "Đã hủy bài tập.");
    expect(remove).toHaveBeenCalledWith(endpoint + "/17");
  }
);
it("chặn truy cập khi thiếu quyền quản lý", () => {
  hasPermission.mockReturnValue(false);
  const get = vi.spyOn(apiClient, "get");
  render(<Page />);
  expect(get).not.toHaveBeenCalled();
  expect(screen.getByText(/không có quyền/)).toBeVisible();
});
it.each(["REQUIREMENT_SEARCH", "REQUIREMENT_RECEIVE"])(
  "ẩn tạo bài khi thiếu %s",
  async (code) => {
    hasPermission.mockImplementation((p) => p !== code);
    setup();
    render(<Page />);
    await screen.findByText(task.title);
    expect(screen.queryByText("+ Giao bài tập mới")).toBeNull();
  }
);
it("thử lại sau lỗi tải lớp", async () => {
  const get = vi
    .spyOn(apiClient, "get")
    .mockRejectedValueOnce(new Error())
    .mockResolvedValue([]);
  render(<Page />);
  fireEvent.click(await screen.findByText("Thử lại"));
  await waitFor(() => expect(get).toHaveBeenCalledTimes(2));
  expect(await screen.findByText(/chưa phụ trách/)).toBeVisible();
});
it("áp dụng hạn theo số ngày, hạn dự án hoặc 14 ngày và tạo mốc trống nếu cần", () => {
  const fallback = {
    ...source,
    milestones: [{ ...source.milestones[0], dueOffsetDays: 0 }],
  };
  expect(inherit(source, 0)[0].dueAt).toBe("1970-01-08T00:00:00.000Z");
  expect(inherit(fallback, 0)[0].dueAt).toBe("1970-01-15T00:00:00.000Z");
  expect(
    inherit({ ...fallback, overallDeadline: milestone.dueAt }, 0)[0].dueAt
  ).toBe(milestone.dueAt);
  expect(
    inherit({ ...source, milestones: [] }, 0)[0].sourceMilestoneId
  ).toBeNull();
});
