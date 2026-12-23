import { apiClient } from "@/lib/api-client";
import type { PageResponse } from "@/types/api";

export type RequirementStatus = "DRAFT" | "PUBLISHED" | "CLOSED";

export interface EnterpriseMilestone {
  id: number;
  title: string;
  deliverableDescription: string | null;
  orderIndex: number;
  dueOffsetDays: number;
}

export interface EnterpriseRequirement {
  id: number;
  enterpriseId: number | null;
  companyName: string | null;
  title: string;
  objective: string | null;
  description: string;
  domainTag: string | null;
  techStack: string | null;
  status: RequirementStatus;
  registrationDeadline: string | null;
  overallDeadline: string | null;
  hasReceptions: boolean;
  receptionCount: number;
  milestones: EnterpriseMilestone[];
  createdAt: string;
  updatedAt: string;
}

export interface MilestonePayload {
  title: string;
  deliverableDescription: string | null;
  orderIndex: number;
  dueOffsetDays: number;
}

export interface CreateRequirementPayload {
  title: string;
  objective: string | null;
  description: string;
  domainTag: string | null;
  techStack: string | null;
  status: RequirementStatus;
  registrationDeadline: string | null;
  overallDeadline: string | null;
  milestones: MilestonePayload[];
}

export interface UpdateRequirementPayload {
  title: string;
  objective: string | null;
  description: string;
  domainTag: string | null;
  techStack: string | null;
  registrationDeadline: string | null;
  overallDeadline: string | null;
  milestones: MilestonePayload[];
}

export function listEnterpriseRequirements(params: {
  status?: RequirementStatus | "";
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PageResponse<EnterpriseRequirement>> {
  const query = new URLSearchParams();
  if (params.status) query.set("status", params.status);
  if (params.keyword?.trim()) query.set("keyword", params.keyword.trim());
  query.set("page", String(params.page ?? 0));
  query.set("size", String(params.size ?? 12));
  return apiClient.get<PageResponse<EnterpriseRequirement>>(
    `/enterprise/requirements?${query.toString()}`
  );
}

export function getEnterpriseRequirement(
  id: number
): Promise<EnterpriseRequirement> {
  return apiClient.get<EnterpriseRequirement>(`/enterprise/requirements/${id}`);
}

export function createEnterpriseRequirement(
  payload: CreateRequirementPayload
): Promise<EnterpriseRequirement> {
  return apiClient.post<EnterpriseRequirement>(
    "/enterprise/requirements",
    payload
  );
}

export function updateEnterpriseRequirement(
  id: number,
  payload: UpdateRequirementPayload
): Promise<EnterpriseRequirement> {
  return apiClient.put<EnterpriseRequirement>(
    `/enterprise/requirements/${id}`,
    payload
  );
}

export function changeRequirementStatus(
  id: number,
  status: RequirementStatus
): Promise<EnterpriseRequirement> {
  return apiClient.patch<EnterpriseRequirement>(
    `/enterprise/requirements/${id}/status`,
    { status }
  );
}

export function deleteEnterpriseRequirement(id: number): Promise<void> {
  return apiClient.delete<void>(`/enterprise/requirements/${id}`);
}

export function formatShortDate(iso: string | null): string {
  if (!iso) return "Chưa đặt";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "Chưa đặt";
  return date.toLocaleDateString("vi-VN");
}
