import {
  render,
  screen,
  fireEvent,
  within,
  waitFor,
} from "@testing-library/react";
import { it, vi, expect, afterEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Groups from "./page";
import Assignments from "../assignments/page";
import type { Group, Invitation } from "./model";

const hasPermission = vi.hoisted(() =>
  vi.fn((p: string) => ["GROUP_MANAGE", "SUBMISSION_MANAGE"].includes(p))
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({ user: { id: 10, role: "STUDENT" }, hasPermission }),
}));
afterEach(() => {
  vi.restoreAllMocks();
  hasPermission.mockReset();
});
const group: Group = {
  id: 11,
  name: "Sóng",
  assignmentId: 40,
  assignmentTitle: "Kho hàng",
  classCode: "INT01",
  status: "ACTIVE",
  leaderName: "An",
  leaderUserId: 10,
  memberCount: 1,
  minGroupSize: 2,
  maxGroupSize: 3,
  groupLocked: false,
  members: [
    {
      studentUserId: 10,
      studentCode: "SV10",
      fullName: "An",
      email: "an@example.test",
      leader: true,
    },
  ],
  pendingInvitations: [],
};
const invite: Invitation = {
  id: 90,
  groupId: 11,
  groupName: "Sóng",
  assignmentId: 40,
  assignmentTitle: "Kho hàng",
  classCode: "INT01",
  invitedStudentId: 21,
  invitedStudentName: "Bình",
  invitedStudentCode: "23001234",
  invitedByName: "An",
  expiresAt: "2099-12-31T00:00:00Z",
};
const incoming = {
  ...invite,
  groupId: 14,
  groupName: "Gió",
  assignmentId: 41,
  assignmentTitle: "Thư viện",
  invitedStudentId: 10,
};
import { ToastProvider } from "@/contexts/toast-context";

const renderWithToast = (ui: React.ReactElement) =>
  render(<ToastProvider>{ui}</ToastProvider>);

function setup(groups: Group[] = [], invitations: Invitation[] = []) {
  return vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce(groups)
    .mockImplementation(async (path) => {
      if (path === "/student/assignments") return [];
      if (path === "/groups/invitations/me") return invitations;
      if (path === "/groups/11/milestones")
        return [
          {
            milestoneId: 5,
            title: "Đặc tả",
            dueAt: "2099-02-03T00:00:00Z",
            progressStatus: "IN_PROGRESS",
          },
        ];
      if (path === "/groups/11") return groups[0] ?? group;
      if (path.startsWith("/groups/my?assignmentId="))
        return groups.filter((g) => path.endsWith("=" + g.assignmentId));
      throw new Error(path);
    });
}
const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
const change = (label: RegExp, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
async function start() {
  renderWithToast(<Groups />);
  await screen.findByText("Không có lời mời đang chờ");
  click("+ Tạo nhóm mới");
  change(/ID bài tập/, "40");
  change(/Tên nhóm/, " Sóng ");
}
async function openInvite() {
  renderWithToast(<Groups />);
  await screen.findByText("Không có lời mời đang chờ");
  click("Mời thành viên");
  change(/ID tài khoản/, "21");
}
it("đang tải rồi hiển thị danh sách rỗng", async () => {
  setup();
  renderWithToast(<Groups />);
  expect(screen.getByLabelText("Đang tải")).toBeVisible();
  await screen.findByText("Không có lời mời đang chờ");
  expect(screen.getByText("Bạn chưa tham gia nhóm nào")).toBeVisible();
});
it("không gọi API khi thiếu quyền", () => {
  hasPermission.mockReturnValue(false);
  const get = vi.spyOn(apiClient, "get");
  renderWithToast(<Groups />);
  expect(get).not.toHaveBeenCalled();
  expect(screen.getByText(/không có quyền/)).toBeVisible();
});
it("báo phiên đăng nhập hết hạn khi gặp 401", async () => {
  vi.spyOn(apiClient, "get").mockRejectedValue(
    new ApiClientError(401, "UNAUTHORIZED", "Unauthorized")
  );
  renderWithToast(<Groups />);
  expect(await screen.findByText(/Phiên đăng nhập đã hết hạn/)).toBeVisible();
  expect(screen.queryByText("+ Tạo nhóm mới")).toBeNull();
});
it("bỏ lời mời hết hạn, cho mời lại với thời hạn tùy chọn", async () => {
  const expiresAt = "2020-01-01T00:00:00Z";
  setup(
    [{ ...group, pendingInvitations: [{ ...invite, expiresAt }] }],
    [{ ...incoming, expiresAt }]
  );
  const post = vi.spyOn(apiClient, "post").mockResolvedValue(invite);
  await openInvite();
  change(/Thời hạn/, "168");
  click("Gửi lời mời");
  await screen.findByText("Đã gửi lời mời đến Bình.");
  expect(post).toHaveBeenCalledWith("/groups/11/invitations", {
    invitedStudentId: 21,
    expiresInHours: 168,
  });
  expect(screen.getByText("Lời mời đang chờ (1)")).toBeVisible();
});
it("tải lại khi lỗi mạng", async () => {
  vi.spyOn(apiClient, "get")
    .mockRejectedValueOnce(new Error())
    .mockResolvedValue([]);
  renderWithToast(<Groups />);
  fireEvent.click(await screen.findByText("Thử lại"));
  await screen.findByText("Không có lời mời đang chờ");
});
it("hiển thị bài có nhóm cùng hạn mốc và tạo nhóm ở bài khác", async () => {
  const get = setup([group], [incoming, { ...incoming, id: 99 }]);
  const post = vi.spyOn(apiClient, "post").mockResolvedValue({
    ...group,
    id: 12,
    assignmentId: 41,
    assignmentTitle: "Thư viện",
  });
  renderWithToast(<Assignments />);
  await screen.findByText("Đặc tả");
  expect(screen.getByText(/Hạn nộp/)).toBeVisible();
  expect(screen.getByText("Kho hàng")).toBeVisible();
  expect(screen.getByText("Thư viện")).toBeVisible();
  click("Tạo nhóm");
  change(/Tên nhóm/, "Sóng");
  fireEvent.click(within(screen.getByRole("dialog")).getByText("Tạo nhóm"));
  await screen.findByText("Đã tạo nhóm Sóng.");
  expect(get).toHaveBeenCalledWith("/groups/my?assignmentId=41");
  expect(post).toHaveBeenCalledWith("/groups", {
    assignmentId: 41,
    name: "Sóng",
  });
});
it("xem chi tiết nhóm và lời mời có hạn", async () => {
  const get = setup([{ ...group, pendingInvitations: [invite] }], [incoming]);
  renderWithToast(<Groups />);
  await screen.findByText("Gió");
  click("Xem nhóm");
  await screen.findByText("Bình · 23001234");
  expect(get).toHaveBeenCalledWith("/groups/11");
  expect(screen.getByText(/Hết hạn/)).toBeVisible();
  expect(screen.getByText(/SV10/)).toBeVisible();
});
it("từ chối tên trống, quá dài và ID sai", async () => {
  setup();
  const post = vi.spyOn(apiClient, "post");
  await start();
  change(/Tên nhóm/, "   ");
  click("Tạo nhóm");
  expect(screen.getByText("Nhập tên nhóm.")).toBeVisible();
  change(/Tên nhóm/, "a".repeat(151));
  change(/ID bài tập/, "0");
  click("Tạo nhóm");
  expect(screen.getByText(/tối đa 150/)).toBeVisible();
  expect(screen.getByText(/ID bài tập hợp lệ/)).toBeVisible();
  expect(post).not.toHaveBeenCalled();
});
it("không tạo lần hai cho cùng bài tập", async () => {
  setup([group]);
  const post = vi.spyOn(apiClient, "post");
  await start();
  expect(screen.getByText("Tạo nhóm")).toBeDisabled();
  expect(post).not.toHaveBeenCalled();
});
it("kiểm tra lại nhóm trước khi tạo và nhận ra nhóm vừa tham gia", async () => {
  const get = setup();
  const post = vi.spyOn(apiClient, "post");
  await start();
  get.mockResolvedValueOnce([group]);
  click("Tạo nhóm");
  await screen.findByText("Bạn đã có nhóm trong bài tập này.");
  expect(post).not.toHaveBeenCalled();
});
it("chặn gửi trùng và cho thử lại lời mời mà không tạo nhóm lần hai", async () => {
  setup();
  const pending = Promise.withResolvers<Group>();
  const post = vi
    .spyOn(apiClient, "post")
    .mockReturnValueOnce(pending.promise)
    .mockRejectedValueOnce(
      new ApiClientError(403, "FORBIDDEN", "Sinh viên ngoài lớp")
    )
    .mockResolvedValueOnce(invite);
  await start();
  click("Tạo nhóm");
  click("Tạo nhóm");
  await waitFor(() => expect(post).toHaveBeenCalledTimes(1));
  pending.resolve(group);
  await screen.findByText("Đã tạo nhóm Sóng.");
  click("Mời thành viên");
  change(/ID tài khoản/, "21");
  click("Gửi lời mời");
  click("Gửi lời mời");
  await screen.findByText(/Sinh viên ngoài lớp/);
  expect(screen.getByText("Đã tạo nhóm Sóng.")).toBeVisible();
  click("Thử lại");
  await screen.findByText("Đã gửi lời mời đến Bình.");
  expect(post.mock.calls.map((c) => c[0])).toEqual([
    "/groups",
    "/groups/11/invitations",
    "/groups/11/invitations",
  ]);
  expect(post).toHaveBeenNthCalledWith(1, "/groups", {
    assignmentId: 40,
    name: "Sóng",
  });
  expect(post).toHaveBeenLastCalledWith("/groups/11/invitations", {
    invitedStudentId: 21,
    expiresInHours: 72,
  });
});
it.each([
  { leaderUserId: 20 },
  { groupLocked: true },
  { memberCount: 3 },
  { status: "DISBANDED" as const },
])("ẩn chức năng mời khi %o", async (flags) => {
  setup([{ ...group, ...flags }]);
  renderWithToast(<Groups />);
  await screen.findByText("Không có lời mời đang chờ");
  expect(screen.queryByText("Mời thành viên")).toBeNull();
});
it("chặn tự mời, thành viên, lời mời trùng và thời hạn sai", async () => {
  setup([
    {
      ...group,
      pendingInvitations: [invite],
      members: [
        ...group.members,
        { ...group.members[0], studentUserId: 22, leader: false },
      ],
      memberCount: 2,
    },
  ]);
  const post = vi.spyOn(apiClient, "post");
  await openInvite();
  for (const [id, reason] of [
    ["10", "Bạn không thể tự mời mình."],
    ["21", "Sinh viên đã có lời mời đang chờ."],
    ["22", "Sinh viên đã là thành viên nhóm."],
  ]) {
    change(/ID tài khoản/, id);
    click("Gửi lời mời");
    expect(screen.getByText(reason)).toBeVisible();
  }
  change(/ID tài khoản/, "30");
  change(/Thời hạn/, "169");
  click("Gửi lời mời");
  expect(screen.getByText(/1 đến 168/)).toBeVisible();
  expect(post).not.toHaveBeenCalled();
});
it("không mời khi nhóm vừa đầy", async () => {
  const get = setup([group]);
  const post = vi.spyOn(apiClient, "post");
  await openInvite();
  get.mockResolvedValueOnce({ ...group, memberCount: 3 });
  click("Gửi lời mời");
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
  expect(post).not.toHaveBeenCalled();
  expect(screen.getAllByText("Nhóm đã đủ thành viên.").length).toBeGreaterThan(
    0
  );
});
it.each([400, 403, 404, 409])("giữ tên nhóm khi gặp lỗi %i", async (status) => {
  setup();
  vi.spyOn(apiClient, "post").mockRejectedValue(
    new ApiClientError(status, "ERROR", "Không thể tạo nhóm")
  );
  await start();
  click("Tạo nhóm");
  await screen.findByText("Không thể tạo nhóm");
  expect(screen.getByLabelText(/Tên nhóm/)).toHaveValue(" Sóng ");
  expect(screen.getByText("Tạo nhóm")).toBeEnabled();
});
it("hiển thị lỗi 409 khi sinh viên thuộc nhóm khác", async () => {
  setup([group]);
  vi.spyOn(apiClient, "post").mockRejectedValue(
    new ApiClientError(409, "CONFLICT", "Đã thuộc nhóm khác")
  );
  await openInvite();
  click("Gửi lời mời");
  await screen.findByText(/Đã thuộc nhóm khác/);
  expect(screen.getByText("Thử lại")).toBeEnabled();
});
