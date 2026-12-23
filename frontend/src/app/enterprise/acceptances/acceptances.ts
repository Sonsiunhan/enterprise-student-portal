import { apiClient } from "@/lib/api-client";
import type { PageResponse } from "@/types/api";

export type AcceptanceStatus = "APPROVED" | "NEEDS_REVISION" | "REJECTED";

export interface BaseMilestoneSummary {
  id: number;
  title: string;
  deliverableDescription: string | null;
  orderIndex: number;
  dueOffsetDays: number;
}

export interface RequirementSummary {
  id: number;
  title: string;
  domainTag: string | null;
  status: string;
  milestones: BaseMilestoneSummary[];
}

export interface SubmissionDetail {
  id: number;
  groupId: number;
  assignmentMilestoneId: number;
  versionNumber: number;
  fileId: number;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  sha256Hash: string;
  submittedByUserId: number;
  submittedByName: string;
  note: string | null;
  submittedAt: string;
}

export interface AcceptanceDetail {
  id: number;
  submissionId: number;
  versionNumber: number;
  status: AcceptanceStatus;
  feedback: string | null;
  evaluatedAt: string;
}

export interface EnterpriseSubmissionItem {
  groupName: string;
  submission: SubmissionDetail;
  acceptance: AcceptanceDetail | null;
}

export interface PresignedDownloadTicket {
  downloadUrl: string;
  fileId: number;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  sha256Hash: string;
  expiresInSeconds: number;
}

export interface SaveAcceptancePayload {
  status: AcceptanceStatus;
  feedback: string;
}

export async function listMyRequirementsForAcceptance(): Promise<
  RequirementSummary[]
> {
  const res = await apiClient.get<PageResponse<RequirementSummary>>(
    "/enterprise/requirements?page=0&size=100"
  );
  return res.items ?? [];
}

export function getMilestoneSubmissions(
  milestoneId: number
): Promise<EnterpriseSubmissionItem[]> {
  return apiClient.get<EnterpriseSubmissionItem[]>(
    `/enterprise/milestones/${milestoneId}/submissions`
  );
}

export function requestSubmissionDownloadUrl(
  fileId: number
): Promise<PresignedDownloadTicket> {
  return apiClient.get<PresignedDownloadTicket>(
    `/files/${fileId}/download-url`
  );
}

export function saveSubmissionAcceptance(
  submissionId: number,
  payload: SaveAcceptancePayload
): Promise<AcceptanceDetail> {
  return apiClient.post<AcceptanceDetail>(
    `/enterprise/submissions/${submissionId}/acceptance`,
    payload
  );
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function formatDateTime(iso: string | null): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "—";
  return d.toLocaleString("vi-VN");
}
