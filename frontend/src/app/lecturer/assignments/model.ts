import { ApiClientError } from "@/lib/api-client";
export const endpoint = "/lecturer/assignments";
export const statuses = {
  ACTIVE: "Đang hoạt động",
  CANCELLED: "Đã hủy",
  COMPLETED: "Đã hoàn thành",
};
export interface Course {
  id: number;
  classCode: string;
  courseName: string;
  semester: string;
}
export interface Reception {
  receptionId: number;
  requirementId: number;
  requirementTitle: string;
  companyName: string;
}
export interface Source {
  title: string;
  overallDeadline: string | null;
  milestones: {
    id: number;
    title: string;
    deliverableDescription: string | null;
    orderIndex: number;
    dueOffsetDays: number;
  }[];
}
export interface Milestone {
  sourceMilestoneId: number | null;
  title: string;
  deliverableDescription: string | null;
  dueAt: string;
  maxSubmissions: number | null;
  orderIndex: number;
}
export interface Assignment extends Course {
  courseClassId: number;
  receptionId: number;
  requirementTitle: string;
  enterpriseName: string;
  title: string;
  instructions: string | null;
  minGroupSize: number;
  maxGroupSize: number;
  maxSubmissionsPerMilestone: number;
  groupLocked: boolean;
  hasSubmissions: boolean;
  status: keyof typeof statuses;
  milestones: Milestone[];
}
export function canModify(item: Assignment) {
  return item.status !== "CANCELLED" && !item.hasSubmissions;
}
export function courseLabel(c: Course) {
  return [c.classCode, c.courseName, c.semester].join(" · ");
}
export function errorText(e: unknown) {
  return e instanceof ApiClientError
    ? e.message
    : "Không thể thực hiện yêu cầu. Vui lòng thử lại.";
}
export function localTime(iso: string) {
  if (!iso) return "";
  const d = new Date(iso);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16);
}
export function blank(orderIndex: number): Milestone {
  return {
    sourceMilestoneId: null,
    title: "",
    deliverableDescription: "",
    orderIndex,
    dueAt: "",
    maxSubmissions: null,
  };
}
export function inherit(source: Source, now: number) {
  const rows = source.milestones.map((m) => {
    const days =
      m.dueOffsetDays > 0 ? m.dueOffsetDays : 14 * Math.max(1, m.orderIndex);
    const dueAt =
      m.dueOffsetDays <= 0 && source.overallDeadline
        ? source.overallDeadline
        : new Date(now + days * 86400000).toISOString();
    return {
      ...blank(m.orderIndex),
      sourceMilestoneId: m.id,
      title: m.title,
      deliverableDescription: m.deliverableDescription,
      dueAt,
    };
  });
  return rows.length ? rows : [blank(1)];
}

export function readForm(
  form: FormData,
  rows: Milestone[],
  existing?: Assignment
) {
  const errors: Record<string, string> = {};
  const text = (key: string) => String(form.get(key) ?? "").trim();
  function title(key: string) {
    const value = text(key);
    if (!value || value.length > 255)
      errors[key] = "Nhập tiêu đề từ 1 đến 255 ký tự.";
    return value;
  }
  function positive(key: string) {
    const n = Number(text(key));
    if (!Number.isInteger(n) || n < 1 || n > 2147483647)
      errors[key] = "Nhập số nguyên dương hợp lệ.";
    return n;
  }
  const minGroupSize = positive("minGroupSize"),
    maxGroupSize = positive("maxGroupSize");
  if (maxGroupSize < minGroupSize)
    errors.maxGroupSize = "Số tối đa phải từ số tối thiểu trở lên.";
  const milestones = rows.map((row, i) => {
    const prefix = "milestones[" + i + "].";
    const time = text(prefix + "dueAt");
    const unchanged = existing && row.dueAt && time === localTime(row.dueAt);
    const date = new Date(time);
    if (
      !unchanged &&
      (!Number.isFinite(date.getTime()) || date.getTime() <= Date.now())
    )
      errors[prefix + "dueAt"] = "Chọn hạn nộp trong tương lai.";
    const limit = prefix + "maxSubmissions";
    return {
      sourceMilestoneId: row.sourceMilestoneId,
      orderIndex: i + 1,
      title: title(prefix + "title"),
      deliverableDescription: text(prefix + "deliverableDescription") || null,
      dueAt: unchanged
        ? row.dueAt
        : errors[prefix + "dueAt"]
          ? ""
          : date.toISOString(),
      maxSubmissions: text(limit) ? positive(limit) : null,
    };
  });
  return {
    errors,
    body: {
      title: title("title"),
      instructions: text("instructions") || null,
      minGroupSize,
      maxGroupSize,
      maxSubmissionsPerMilestone: positive("maxSubmissionsPerMilestone"),
      milestones,
    },
  };
}
