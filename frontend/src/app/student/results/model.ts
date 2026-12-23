import { apiClient, ApiClientError } from "@/lib/api-client";

export interface Group {
  id: number;
  name: string;
  assignmentTitle: string;
  classCode: string;
  status: "ACTIVE" | "DISBANDED";
  members: { studentUserId: number }[];
}
interface Version {
  submissionId: number;
  versionNumber: number;
}
interface Grade extends Version {
  published: boolean;
  score: number | null;
  comment: string | null;
  publishedAt: string | null;
}
interface Acceptance extends Version {
  status: "APPROVED" | "NEEDS_REVISION" | "REJECTED";
  feedback: string | null;
  evaluatedAt: string;
}
interface Evaluation {
  milestone: { id: number; title: string; orderIndex: number };
  academicResults: Grade[];
  acceptanceResults: Acceptance[];
}
export interface ResultVersion extends Version {
  grade?: { score: number; comment: string | null; publishedAt: string | null };
  acceptance?: Acceptance;
}
export interface Result {
  milestone: Evaluation["milestone"];
  versions: ResultVersion[];
}

export function visibleResults(data: Evaluation[]): Result[] {
  return data.map(({ milestone, academicResults, acceptanceResults }) => {
    // Version numbers restart for each milestone. Never join the two arrays by position.
    const versions = new Map<string, ResultVersion>();
    function version({ submissionId, versionNumber }: Version) {
      const key = submissionId + ":" + versionNumber;
      const row: ResultVersion = versions.get(key) ?? {
        submissionId,
        versionNumber,
      };
      versions.set(key, row);
      return row;
    }
    for (const grade of academicResults ?? []) {
      const { score } = grade;
      if (
        grade.published !== true ||
        typeof score !== "number" ||
        !Number.isFinite(score) ||
        score < 0 ||
        score > 10
      )
        continue;
      version(grade).grade = {
        score,
        comment: grade.comment,
        publishedAt: grade.publishedAt,
      };
    }
    for (const item of acceptanceResults ?? []) {
      if (["APPROVED", "NEEDS_REVISION", "REJECTED"].includes(item.status))
        version(item).acceptance = item;
    }
    return {
      milestone,
      versions: Array.from(versions.values()).sort(
        (a, b) => b.versionNumber - a.versionNumber
      ),
    };
  });
}

export async function loadResults(groupId: number) {
  const data = await apiClient.get<Evaluation[]>(
    "/student/groups/" + groupId + "/evaluations"
  );
  return visibleResults(data ?? []);
}
export function errorText(error: unknown) {
  if (error instanceof ApiClientError) {
    switch (error.status) {
      case 401:
        return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
      case 403:
        return "Bạn không có quyền xem dữ liệu này.";
      case 404:
        return "Không tìm thấy nhóm hoặc dữ liệu yêu cầu.";
    }
  }
  return "Không tải được dữ liệu. Vui lòng thử lại.";
}
export function time(value: string) {
  return new Date(value).toLocaleString("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  });
}
