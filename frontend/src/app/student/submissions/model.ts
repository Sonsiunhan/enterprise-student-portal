import { ApiClientError } from "@/lib/api-client";
export interface Group {
  id: number;
  name: string;
  classCode: string;
  assignmentTitle: string;
  status: "ACTIVE" | "DISBANDED";
  leaderUserId: number;
  groupLocked: boolean;
  members: { studentUserId: number }[];
}
export interface Submission {
  id: number;
  versionNumber: number;
  fileId: number;
  originalFilename: string;
  sizeBytes: number;
  submittedByName: string;
  submittedAt: string;
  note: string | null;
  idempotencyKey: string | null;
}
export interface Milestone {
  milestoneId: number;
  orderIndex: number;
  title: string;
  deliverableDescription: string | null;
  dueAt: string;
  overdue: boolean;
  submissionCount: number;
  maxSubmissions: number;
  remainingSubmissions: number;
  progressPercent: number;
  progressStatus: "IN_PROGRESS" | "SUBMITTED" | "OVERDUE";
  progressNote: string | null;
  submissions: Submission[];
}
export function member(group: Group, userId: number) {
  return (
    group.status === "ACTIVE" &&
    group.members.some((m) => m.studentUserId === userId)
  );
}
export function blocked(m: Milestone, now: number) {
  if (m.overdue || Date.parse(m.dueAt) < now) return "Đã quá hạn nộp bài.";
  if (m.remainingSubmissions <= 0) return "Đã hết lượt nộp.";
  return "";
}
export function dateLabel(value: string) {
  return new Date(value).toLocaleString("vi-VN");
}
export function message(e: unknown) {
  if (e instanceof ApiClientError) {
    if (e.status === 401)
      return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
    if (e.status === 413) return "Tệp vượt giới hạn dung lượng cho phép.";
    return e.fieldErrors[0]?.message || e.message;
  }
  return "Không thể kết nối. Vui lòng thử lại.";
}
export function failure(text: string) {
  return new ApiClientError(0, "SUBMISSION", text);
}
export function milestonesPath(groupId: number) {
  return "/groups/" + groupId + "/milestones";
}
