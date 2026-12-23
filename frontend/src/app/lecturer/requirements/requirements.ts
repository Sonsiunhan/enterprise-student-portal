import { useEffect, useState } from "react";
import { apiClient, ApiClientError } from "@/lib/api-client";

interface Project {
  companyName: string;
  domainTag: string;
}
export interface Summary extends Project {
  id: number;
  title: string;
  objective: string;
  techStack: string | null;
  registrationDeadline: string | null;
  overallDeadline: string | null;
  registrationOpen: boolean;
  receivedByCurrentLecturer: boolean;
  status: "PUBLISHED" | "CLOSED" | "DRAFT";
}
export interface Detail extends Summary {
  description: string;
  companyWebsite: string | null;
  companyDescription: string | null;
  milestones: {
    id: number;
    title: string;
    deliverableDescription: string;
    dueOffsetDays: number;
  }[];
}
export interface Reception extends Project {
  requirementId: number;
  requirementTitle: string;
  receivedAt: string;
  requirementStatus: Summary["status"];
  notes: string | null;
  assignedToClass: boolean;
}

export function dateLabel(value: string | null) {
  return value
    ? new Date(value).toLocaleString("vi-VN", {
        dateStyle: "short",
        timeStyle: "short",
        timeZone: "Asia/Ho_Chi_Minh",
      })
    : "Không giới hạn";
}
export function message(error: unknown) {
  return error instanceof ApiClientError
    ? error.message
    : "Không thể thực hiện yêu cầu. Vui lòng thử lại.";
}

export function useRequirementData<T>(path: string) {
  const [data, setData] = useState<T>();
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    apiClient.get<T>(path).then(
      (result) => {
        if (active) setData(result);
      },
      (err) => {
        if (active) setError(message(err));
      }
    );
    return () => {
      active = false;
    };
  }, [path]);
  return { data, error };
}
