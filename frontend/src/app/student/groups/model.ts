import { ApiClientError } from "@/lib/api-client";

export interface AssignmentRef {
  assignmentId: number;
  assignmentTitle: string;
  classCode: string;
}
export interface Invitation extends AssignmentRef {
  id: number;
  groupId: number;
  groupName: string;
  status?: "INVITATION_PENDING" | "ACCEPTED" | "DECLINED" | "EXPIRED";
  invitedStudentId: number;
  invitedStudentName: string;
  invitedStudentCode: string;
  invitedByName: string;
  expiresAt: string;
}
export interface Group extends AssignmentRef {
  id: number;
  name: string;
  status: "ACTIVE" | "DISBANDED";
  leaderUserId: number;
  leaderName: string;
  minGroupSize: number;
  maxGroupSize: number;
  groupLocked: boolean;
  memberCount: number;
  members: {
    studentUserId: number;
    studentCode: string;
    fullName: string;
    email: string;
    leader: boolean;
  }[];
  pendingInvitations: Invitation[];
}
export interface Milestone {
  milestoneId: number;
  title: string;
  dueAt: string;
  progressStatus: "IN_PROGRESS" | "SUBMITTED" | "OVERDUE";
}
export function dateLabel(value: string) {
  return new Date(value).toLocaleString("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  });
}
export function message(error: unknown) {
  if (error instanceof ApiClientError) {
    if (error.status === 401)
      return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
    return error.fieldErrors[0]?.message || error.message;
  }
  return "Không thể kết nối đến máy chủ. Vui lòng thử lại.";
}
export function positiveId(raw: string) {
  const value = Number(raw);
  return /^[1-9]\d*$/.test(raw.trim()) && Number.isSafeInteger(value)
    ? value
    : 0;
}
export function blocked(group: Group, userId: number) {
  if (group.status !== "ACTIVE") return "Nhóm đã giải tán.";
  if (group.groupLocked) return "Danh sách nhóm đã khóa.";
  if (group.leaderUserId !== userId)
    return "Chỉ trưởng nhóm được mời thành viên.";
  if (group.memberCount >= group.maxGroupSize) return "Nhóm đã đủ thành viên.";
  return "";
}
export function inviteError(group: Group, userId: number, id: number) {
  if (!id) return "Nhập ID tài khoản hợp lệ.";
  if (id === userId) return "Bạn không thể tự mời mình.";
  if (group.members.some((member) => member.studentUserId === id))
    return "Sinh viên đã là thành viên nhóm.";
  if (
    group.pendingInvitations.some(
      (inv) =>
        inv.invitedStudentId === id && Date.parse(inv.expiresAt) > Date.now()
    )
  )
    return "Sinh viên đã có lời mời đang chờ.";
  return "";
}
