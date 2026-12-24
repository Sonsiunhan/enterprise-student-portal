import { render, screen, fireEvent, within } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import { apiClient, ApiClientError } from "@/lib/api-client";
import Groups from "./page";
import type { Group, Invitation } from "./model";

const permission = vi.hoisted(() =>
  vi.fn((code: string) => code === "GROUP_MANAGE")
);
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    user: { id: 10, role: "STUDENT" },
    hasPermission: permission,
  }),
}));
afterEach(() => {
  vi.restoreAllMocks();
  permission.mockReset();
});
const me = {
  studentUserId: 10,
  studentCode: "SV01",
  fullName: "An",
  email: "a@example.test",
  leader: true,
};
const peer = {
  studentUserId: 20,
  studentCode: "SV02",
  fullName: "Bình",
  email: "b@example.test",
  leader: false,
};
const solo: Group = {
  id: 7,
  name: "Sao",
  assignmentId: 3,
  assignmentTitle: "Thiết kế",
  classCode: "INT",
  status: "ACTIVE",
  leaderUserId: 10,
  leaderName: "An",
  members: [me],
  memberCount: 1,
  minGroupSize: 2,
  maxGroupSize: 4,
  groupLocked: false,
  pendingInvitations: [],
};
const team = { ...solo, members: [me, peer], memberCount: 2 };
const member = {
  ...team,
  leaderUserId: 20,
  leaderName: "Bình",
  members: [
    { ...me, leader: false },
    { ...peer, leader: true },
  ],
};
const invitation: Invitation = {
  id: 80,
  assignmentId: 3,
  assignmentTitle: "Thiết kế",
  groupId: 7,
  groupName: "Sao",
  classCode: "INT",
  invitedStudentId: 10,
  invitedStudentCode: "SV01",
  invitedStudentName: "An",
  invitedByName: "Bình",
  status: "INVITATION_PENDING",
  expiresAt: "2099-03-01T00:00:00Z",
};
import { ToastProvider } from "@/contexts/toast-context";

const click = (name: string) =>
  fireEvent.click(screen.getByRole("button", { name }));
function setup(groups: Group[] = [], invitations: Invitation[] = []) {
  const get = vi
    .spyOn(apiClient, "get")
    .mockResolvedValueOnce(groups)
    .mockResolvedValueOnce(invitations)
    .mockResolvedValueOnce([]);
  render(
    <ToastProvider>
      <Groups />
    </ToastProvider>
  );
  return get;
}
async function open(group: Group) {
  const get = setup([group]);
  get.mockResolvedValueOnce(group);
  await screen.findByText("Không có lời mời đang chờ");
  click("Xem nhóm");
  await screen.findByText("Chi tiết nhóm");
  return get;
}
it("chấp nhận một lần, đồng bộ nhóm và lời mời cạnh tranh", async () => {
  const get = setup(
    [],
    [invitation, { ...invitation, id: 81, groupId: 8, groupName: "Trăng" }]
  );
  get.mockResolvedValueOnce([member]).mockResolvedValueOnce([]);
  const pending = Promise.withResolvers<Invitation>();
  const patch = vi.spyOn(apiClient, "patch").mockReturnValue(pending.promise);
  await screen.findByText("Trăng");
  fireEvent.click(screen.getAllByText("Chấp nhận")[0]);
  expect(patch).not.toHaveBeenCalled();
  click("Xác nhận");
  click("Xác nhận");
  expect(patch).toHaveBeenCalledTimes(1);
  expect(patch).toHaveBeenCalledWith("/groups/invitations/80/respond", {
    decision: "ACCEPTED",
  });
  pending.resolve({ ...invitation, status: "ACCEPTED" });
  await screen.findByText("Đã tham gia nhóm Sao.");
  await screen.findByText("Không có lời mời đang chờ");
  expect(screen.getByText("Xem nhóm")).toBeVisible();
  expect(screen.queryByText("Trăng")).toBeNull();
  expect(get.mock.calls.map((c) => c[0])).toEqual([
    "/groups/my",
    "/groups/invitations/me",
    "/student/assignments",
    "/groups/my",
    "/groups/invitations/me",
    "/student/assignments",
  ]);
});
it("vẫn từ chối được khi có nhóm đã khóa trong cùng bài tập", async () => {
  const get = setup([{ ...member, id: 9, groupLocked: true }], [invitation]);
  get.mockResolvedValueOnce([member]).mockResolvedValueOnce([]);
  const patch = vi
    .spyOn(apiClient, "patch")
    .mockResolvedValue({ ...invitation, status: "DECLINED" });
  await screen.findByText("Từ chối");
  expect(screen.queryByText("Chấp nhận")).toBeNull();
  click("Từ chối");
  click("Hủy bỏ");
  expect(patch).not.toHaveBeenCalled();
  click("Từ chối");
  click("Xác nhận");
  await screen.findByText("Không có lời mời đang chờ");
  expect(patch).toHaveBeenCalledWith("/groups/invitations/80/respond", {
    decision: "DECLINED",
  });
});
it("loại lời mời đã xử lý, hết hạn và của người khác", async () => {
  setup(
    [],
    [
      { ...invitation, status: "ACCEPTED" },
      { ...invitation, expiresAt: "2000-01-01" },
      { ...invitation, invitedStudentId: 99 },
    ]
  );
  await screen.findByText("Không có lời mời đang chờ");
  expect(screen.queryByText("Chấp nhận")).toBeNull();
});
it("kiểm tra lại hạn ngay khi xác nhận", async () => {
  setup([], [invitation]).mockResolvedValue([]);
  const patch = vi.spyOn(apiClient, "patch");
  fireEvent.click(await screen.findByText("Từ chối"));
  vi.spyOn(Date, "now").mockReturnValue(Date.parse("2099-03-02"));
  click("Xác nhận");
  await screen.findByText("Không có lời mời đang chờ");
  expect(patch).not.toHaveBeenCalled();
});
it.each([400, 403, 404, 409])(
  "đồng bộ lại sau lỗi phản hồi %i",
  async (status) => {
    setup([], [invitation]).mockResolvedValue([]);
    vi.spyOn(apiClient, "patch").mockRejectedValue(
      new ApiClientError(status, "ERROR", "Lời mời không còn hợp lệ")
    );
    fireEvent.click(await screen.findByText("Chấp nhận"));
    click("Xác nhận");
    await screen.findByText("Không có lời mời đang chờ");
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Lời mời không còn hợp lệ"
    );
  }
);
it("chuyển cho thành viên thực tế và mất quyền trưởng nhóm ngay", async () => {
  const patch = vi.spyOn(apiClient, "patch").mockResolvedValue(member);
  await open(team);
  expect(screen.queryByText("Rời nhóm")).toBeNull();
  expect(screen.queryByText("Giải tán nhóm")).toBeNull();
  const select = screen.getByLabelText("Trưởng nhóm mới");
  expect(within(select).getAllByRole("option")).toHaveLength(2);
  expect(within(select).queryByText(/An/)).toBeNull();
  expect(screen.getByText("Chuyển quyền trưởng nhóm")).toBeDisabled();
  fireEvent.change(select, { target: { value: "20" } });
  click("Chuyển quyền trưởng nhóm");
  click("Xác nhận");
  await screen.findByText("Rời nhóm");
  expect(patch).toHaveBeenCalledWith("/groups/7/leader", {
    newLeaderStudentId: 20,
  });
  expect(screen.queryByText("Mời thành viên")).toBeNull();
  expect(screen.queryByText("Chuyển quyền trưởng nhóm")).toBeNull();
  expect(screen.getByText("Trưởng nhóm · Bình")).toBeVisible();
});
it("thành viên chỉ được rời, chấp nhận dữ liệu trả về rỗng", async () => {
  const remove = vi.spyOn(apiClient, "delete").mockResolvedValue(undefined);
  const get = await open(member);
  get.mockResolvedValue([]);
  expect(screen.queryByText("Chuyển quyền trưởng nhóm")).toBeNull();
  expect(screen.queryByText("Giải tán nhóm")).toBeNull();
  click("Rời nhóm");
  click("Xác nhận");
  await screen.findByText("Không có lời mời đang chờ");
  expect(remove).toHaveBeenCalledWith("/groups/7/members/me");
  expect(screen.getByText("Bạn chưa tham gia nhóm nào")).toBeVisible();
});
it.each([solo, team, member])(
  "khóa thay đổi khi danh sách nhóm đã khóa %#",
  async (g) => {
    await open({ ...g, groupLocked: true });
    for (const name of [
      "Rời nhóm",
      "Giải tán nhóm",
      "Chuyển quyền trưởng nhóm",
      "Mời thành viên",
    ])
      expect(screen.queryByText(name)).toBeNull();
  }
);
it("giải tán nhóm chỉ có trưởng nhóm", async () => {
  const remove = vi
    .spyOn(apiClient, "delete")
    .mockResolvedValue({ ...solo, status: "DISBANDED" });
  const get = await open(solo);
  get.mockResolvedValue([]);
  expect(screen.queryByText("Rời nhóm")).toBeNull();
  click("Giải tán nhóm");
  expect(remove).not.toHaveBeenCalled();
  click("Xác nhận");
  await screen.findByText("Không có lời mời đang chờ");
  expect(remove).toHaveBeenCalledWith("/groups/7");
  expect(screen.queryByText("Xem nhóm")).toBeNull();
});
it("giữ nhóm khi backend từ chối do lịch sử nộp", async () => {
  vi.spyOn(apiClient, "delete").mockRejectedValue(
    new ApiClientError(
      409,
      "CONFLICT",
      "Không thể giải tán nhóm đã có lịch sử nộp bài"
    )
  );
  const get = await open(solo);
  get.mockResolvedValueOnce([solo]).mockResolvedValueOnce([]);
  click("Giải tán nhóm");
  click("Xác nhận");
  await screen.findByText("Không có lời mời đang chờ");
  expect(screen.getByRole("alert")).toHaveTextContent(/lịch sử nộp bài/);
  expect(screen.getByText("Xem nhóm")).toBeVisible();
});
it("chỉ tải lại khi lỗi mạng sau khi rời thành công", async () => {
  const remove = vi.spyOn(apiClient, "delete").mockResolvedValue(undefined);
  const get = await open(member);
  get.mockRejectedValueOnce(new Error()).mockResolvedValue([]);
  click("Rời nhóm");
  click("Xác nhận");
  await screen.findByText("Thử lại");
  expect(screen.getByText("Đã rời nhóm Sao.")).toBeVisible();
  expect(screen.queryByText("Rời nhóm")).toBeNull();
  click("Thử lại");
  await screen.findByText("Không có lời mời đang chờ");
  expect(remove).toHaveBeenCalledTimes(1);
});
it("không gửi nếu quyền bị thu hồi trước xác nhận", async () => {
  const remove = vi.spyOn(apiClient, "delete");
  await open(member);
  click("Rời nhóm");
  permission.mockReturnValue(false);
  click("Xác nhận");
  expect(remove).not.toHaveBeenCalled();
});
