import { ApiClientError } from "@/lib/api-client";
export interface Course {
  id: number;
  classCode: string;
  courseName: string;
  semester: string;
}
export interface Milestone {
  id: number;
  sourceMilestoneId: number | null;
  orderIndex: number;
  title: string;
  deliverableDescription: string | null;
  dueAt: string;
  maxSubmissions: number;
}
export interface Assignment {
  id: number;
  title: string;
  status: "ACTIVE" | "CANCELLED" | "COMPLETED";
  instructions: string | null;
  minGroupSize: number;
  maxGroupSize: number;
  maxSubmissionsPerMilestone: number;
  milestones: Milestone[];
}
export interface Grade {
  id: number;
  submissionId: number;
  score: number;
  comment: string | null;
  published: boolean;
  publishedAt: string | null;
}
export interface Review {
  submission: {
    id: number;
    versionNumber: number;
    fileId: number;
    originalFilename: string;
    submittedAt: string;
    submittedByName: string;
    note: string | null;
  };
  grade: Grade | null;
}
export interface Group {
  groupId: number;
  groupName: string;
  progress: {
    progressPercent: number;
    status: "IN_PROGRESS" | "SUBMITTED" | "OVERDUE";
    note: string | null;
  } | null;
  submissions: Review[];
}
export function dateLabel(value: string) {
  return new Date(value).toLocaleString("vi-VN");
}
export function message(e: unknown) {
  return e instanceof ApiClientError
    ? e.message
    : "Không thể thực hiện yêu cầu. Vui lòng thử lại.";
}

// PUT replaces the assignment, so preserve every other value from a fresh GET.
export function limitBody(task: Assignment, id: number, limit: number) {
  const {
    title,
    instructions,
    minGroupSize,
    maxGroupSize,
    maxSubmissionsPerMilestone,
  } = task;
  return {
    title,
    instructions,
    minGroupSize,
    maxGroupSize,
    maxSubmissionsPerMilestone,
    milestones: task.milestones.map((m) => ({
      sourceMilestoneId: m.sourceMilestoneId,
      title: m.title,
      deliverableDescription: m.deliverableDescription,
      orderIndex: m.orderIndex,
      dueAt: m.dueAt,
      maxSubmissions: m.id === id ? limit : m.maxSubmissions,
    })),
  };
}
