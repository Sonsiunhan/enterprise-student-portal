import { apiClient } from "@/lib/api-client";
import type { PageResponse, UserRole } from "@/types/api";

export type ChannelType =
  | "ENTERPRISE_LECTURER"
  | "LECTURER_CLASS"
  | "GROUP_INTERNAL"
  | "PROJECT_TRILATERAL";

export interface DiscussionChannel {
  id: number;
  channelType: ChannelType;
  requirementId: number | null;
  assignmentId: number | null;
  groupId: number | null;
  title: string;
  createdAt: string;
}

export interface DiscussionComment {
  id: number;
  channelId: number;
  sequenceNumber: number;
  authorUserId: number;
  authorName: string;
  authorRole: string | null;
  content: string;
  deleted: boolean;
  moderatedByUserId: number | null;
  moderatedByName: string | null;
  moderationReason: string | null;
  moderatedAt: string | null;
  createdAt: string;
}

export interface ChannelTypeMeta {
  type: ChannelType;
  label: string;
  targetLabel: string;
  roles: readonly UserRole[];
}

export const CHANNEL_TYPE_META: readonly ChannelTypeMeta[] = [
  {
    type: "ENTERPRISE_LECTURER",
    label: "Box Giảng viên – Doanh nghiệp",
    targetLabel: "Mã yêu cầu dự án",
    roles: ["ADMIN", "ENTERPRISE", "LECTURER"],
  },
  {
    type: "LECTURER_CLASS",
    label: "Kênh chung lớp học phần",
    targetLabel: "Mã bài tập lớp",
    roles: ["ADMIN", "LECTURER", "STUDENT"],
  },
  {
    type: "GROUP_INTERNAL",
    label: "Kênh nội bộ nhóm",
    targetLabel: "Mã nhóm sinh viên",
    roles: ["ADMIN", "LECTURER", "STUDENT"],
  },
  {
    type: "PROJECT_TRILATERAL",
    label: "Hỏi đáp đề tài (DN – GV – SV)",
    targetLabel: "Mã nhóm sinh viên",
    roles: ["ADMIN", "ENTERPRISE", "LECTURER", "STUDENT"],
  },
];

export const ROLE_LABELS: Record<string, string> = {
  ADMIN: "Quản trị viên",
  ENTERPRISE: "Doanh nghiệp",
  LECTURER: "Giảng viên",
  STUDENT: "Sinh viên",
};

export function getAllowedChannelTypes(role: UserRole): ChannelTypeMeta[] {
  return CHANNEL_TYPE_META.filter((m) => m.roles.includes(role));
}

export function getChannelTypeLabel(type: ChannelType): string {
  return CHANNEL_TYPE_META.find((m) => m.type === type)?.label ?? type;
}

export interface SuggestedChannelTarget {
  key: string;
  channelType: ChannelType;
  targetId: number;
  label: string;
}

interface RequirementBrief {
  id: number;
  title: string;
}

interface ReceptionBrief {
  requirementId: number;
  requirementTitle?: string;
}

interface AssignmentBrief {
  id: number;
  courseClassName?: string;
  requirementTitle?: string;
}

interface GroupBrief {
  id: number;
  name: string;
  assignmentId?: number;
}

export async function loadSuggestedTargets(
  role: UserRole
): Promise<SuggestedChannelTarget[]> {
  const results: SuggestedChannelTarget[] = [];

  try {
    if (role === "ENTERPRISE") {
      const page = await apiClient.get<PageResponse<RequirementBrief>>(
        "/enterprise/requirements?page=0&size=20"
      );
      for (const req of page.items ?? []) {
        results.push({
          key: `ENTERPRISE_LECTURER-${req.id}`,
          channelType: "ENTERPRISE_LECTURER",
          targetId: req.id,
          label: req.title,
        });
      }
    } else if (role === "LECTURER") {
      const [receptions, assignments] = await Promise.all([
        apiClient
          .get<ReceptionBrief[]>("/requirements/received")
          .catch(() => []),
        apiClient
          .get<AssignmentBrief[]>("/lecturer/assignments")
          .catch(() => []),
      ]);
      for (const rec of receptions ?? []) {
        results.push({
          key: `ENTERPRISE_LECTURER-${rec.requirementId}`,
          channelType: "ENTERPRISE_LECTURER",
          targetId: rec.requirementId,
          label: rec.requirementTitle ?? `Yêu cầu #${rec.requirementId}`,
        });
      }
      for (const asg of assignments ?? []) {
        results.push({
          key: `LECTURER_CLASS-${asg.id}`,
          channelType: "LECTURER_CLASS",
          targetId: asg.id,
          label:
            asg.courseClassName ?? asg.requirementTitle ?? `Bài tập #${asg.id}`,
        });
      }
    } else if (role === "STUDENT") {
      const groups = await apiClient
        .get<GroupBrief[]>("/groups/my")
        .catch(() => []);
      for (const g of groups ?? []) {
        results.push({
          key: `GROUP_INTERNAL-${g.id}`,
          channelType: "GROUP_INTERNAL",
          targetId: g.id,
          label: `${g.name} (Nội bộ)`,
        });
        results.push({
          key: `PROJECT_TRILATERAL-${g.id}`,
          channelType: "PROJECT_TRILATERAL",
          targetId: g.id,
          label: `${g.name} (Hỏi đáp 3 bên)`,
        });
        if (g.assignmentId) {
          results.push({
            key: `LECTURER_CLASS-${g.assignmentId}`,
            channelType: "LECTURER_CLASS",
            targetId: g.assignmentId,
            label: `Lớp bài tập #${g.assignmentId}`,
          });
        }
      }
    }
  } catch {
    return results;
  }

  return results;
}

export function openDiscussionChannel(
  channelType: ChannelType,
  targetId: number
): Promise<DiscussionChannel> {
  return apiClient.post<DiscussionChannel>("/discussions/channels", {
    channelType,
    targetId,
  });
}

export function getChannelComments(
  channelId: number,
  afterSequence?: number
): Promise<PageResponse<DiscussionComment>> {
  const query = new URLSearchParams({ page: "0", size: "100" });
  if (afterSequence !== undefined) {
    query.set("afterSequence", String(afterSequence));
  }
  return apiClient.get<PageResponse<DiscussionComment>>(
    `/discussions/channels/${channelId}/comments?${query.toString()}`
  );
}

export function postChannelComment(
  channelId: number,
  content: string
): Promise<DiscussionComment> {
  return apiClient.post<DiscussionComment>(
    `/discussions/channels/${channelId}/comments`,
    { content }
  );
}

export function moderateChannelComment(
  commentId: number,
  reason: string
): Promise<DiscussionComment> {
  return apiClient.patch<DiscussionComment>(
    `/discussions/comments/${commentId}/moderate`,
    { reason }
  );
}

export function mergeCommentsOrdered(
  existing: DiscussionComment[],
  incoming: DiscussionComment[]
): DiscussionComment[] {
  const map = new Map<number, DiscussionComment>();
  for (const c of existing) map.set(c.id, c);
  for (const c of incoming) map.set(c.id, c);
  return Array.from(map.values()).sort(
    (a, b) => a.sequenceNumber - b.sequenceNumber
  );
}

export function formatCommentTime(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleString("vi-VN");
}
