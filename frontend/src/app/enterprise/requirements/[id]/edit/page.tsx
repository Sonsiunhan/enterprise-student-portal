"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { ApiClientError } from "@/lib/api-client";
import { EmptyState } from "@/components/ui/empty-state";
import {
  getEnterpriseRequirement,
  type EnterpriseRequirement,
} from "../../requirements";
import { RequirementForm } from "../../requirement-form";

export default function EditEnterpriseRequirementPage() {
  const params = useParams<{ id: string }>();
  const requirementId = Number(params?.id);
  const [data, setData] = useState<EnterpriseRequirement | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    if (!Number.isInteger(requirementId) || requirementId <= 0) {
      Promise.resolve().then(() => {
        if (!active) return;
        setError("Mã yêu cầu không hợp lệ.");
        setLoading(false);
      });
      return () => {
        active = false;
      };
    }

    getEnterpriseRequirement(requirementId)
      .then((res) => {
        if (!active) return;
        setData(res);
        setError("");
      })
      .catch((err) => {
        if (!active) return;
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông tin yêu cầu."
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [requirementId]);

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl space-y-4">
        <div className="h-28 animate-pulse rounded-3xl bg-ocean-soft" />
        <div className="h-96 animate-pulse rounded-2xl bg-ocean-soft/70" />
      </div>
    );
  }

  if (error || !data) {
    return (
      <EmptyState
        title={error || "Không tìm thấy yêu cầu dự án."}
        action={
          <Link
            href="/enterprise/requirements"
            className="inline-flex h-10 items-center justify-center rounded-full bg-primary px-5 text-sm font-semibold text-primary-foreground hover:bg-primary-hover"
          >
            Quay lại danh sách
          </Link>
        }
      />
    );
  }

  return <RequirementForm mode="edit" initialData={data} />;
}
