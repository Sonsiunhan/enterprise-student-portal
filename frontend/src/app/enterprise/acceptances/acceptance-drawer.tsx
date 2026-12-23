"use client";

import { useState } from "react";
import { ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { TextareaField } from "@/components/ui/form-field";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  formatDateTime,
  saveSubmissionAcceptance,
  type AcceptanceDetail,
  type AcceptanceStatus,
  type EnterpriseSubmissionItem,
} from "./acceptances";

const STATUS_OPTIONS: { value: AcceptanceStatus; label: string }[] = [
  { value: "APPROVED", label: "Đạt nghiệm thu" },
  { value: "NEEDS_REVISION", label: "Cần chỉnh sửa" },
  { value: "REJECTED", label: "Chưa đạt" },
];

interface AcceptanceDrawerProps {
  item: EnterpriseSubmissionItem;
  onClose: () => void;
  onSaved: (submissionId: number, saved: AcceptanceDetail) => void;
}

export function AcceptanceDrawer({
  item,
  onClose,
  onSaved,
}: AcceptanceDrawerProps) {
  const { submission, acceptance } = item;
  const [status, setStatus] = useState<AcceptanceStatus>(
    acceptance?.status ?? "APPROVED"
  );
  const [feedback, setFeedback] = useState(acceptance?.feedback ?? "");
  const [feedbackError, setFeedbackError] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (saving) return;

    const trimmed = feedback.trim();
    if (status !== "APPROVED" && !trimmed) {
      setFeedbackError(
        "Vui lòng nhập góp ý cụ thể khi yêu cầu chỉnh sửa hoặc chưa đạt."
      );
      return;
    }

    setSaving(true);
    setFeedbackError("");
    setError("");
    try {
      const saved = await saveSubmissionAcceptance(submission.id, {
        status,
        feedback: trimmed,
      });
      onSaved(submission.id, saved);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể lưu kết quả nghiệm thu. Vui lòng thử lại."
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={`Nghiệm thu bài nộp ${item.groupName}`}
      className="fixed inset-0 z-50 flex justify-end bg-slate-900/45"
    >
      <div className="flex h-full w-full max-w-lg flex-col bg-surface shadow-2xl">
        <div className="flex items-center justify-between border-b border-border bg-gradient-to-r from-ocean-dark to-ocean px-6 py-4 text-white">
          <div>
            <h2 className="text-lg font-bold">Nghiệm thu bài nộp</h2>
            <p className="text-xs text-sky-100">
              {item.groupName} · Phiên bản v{submission.versionNumber}
            </p>
          </div>
          <button
            type="button"
            aria-label="Đóng biểu mẫu nghiệm thu"
            onClick={onClose}
            className="grid size-8 place-items-center rounded-full bg-white/15 text-sm font-bold text-white hover:bg-white/25"
          >
            ✕
          </button>
        </div>

        <form
          noValidate
          onSubmit={handleSubmit}
          className="flex flex-1 flex-col gap-5 overflow-y-auto p-6"
        >
          <div className="rounded-xl border border-border bg-surface-muted p-4 text-sm">
            <div className="flex items-center justify-between gap-2">
              <span className="truncate font-semibold text-ocean-dark">
                {submission.originalFilename}
              </span>
              {acceptance && <StatusBadge status={acceptance.status} />}
            </div>
            <p className="mt-1 text-xs text-muted">
              Nộp bởi {submission.submittedByName} ·{" "}
              {formatDateTime(submission.submittedAt)}
            </p>
            {acceptance && (
              <p className="mt-1 text-xs text-muted">
                Nghiệm thu lần cuối: {formatDateTime(acceptance.evaluatedAt)}
              </p>
            )}
          </div>

          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-foreground">
              Trạng thái nghiệm thu <span className="text-red-500">*</span>
            </legend>
            <div className="grid gap-2 sm:grid-cols-3">
              {STATUS_OPTIONS.map((opt) => {
                const selected = status === opt.value;
                return (
                  <label
                    key={opt.value}
                    className={`flex cursor-pointer items-center justify-center rounded-xl border px-3 py-2.5 text-center text-xs font-semibold transition-all ${
                      selected
                        ? "border-ocean bg-ocean text-white shadow-xs"
                        : "border-border bg-surface text-ocean hover:bg-ocean-soft"
                    }`}
                  >
                    <input
                      type="radio"
                      name="acceptanceStatus"
                      value={opt.value}
                      checked={selected}
                      onChange={() => {
                        setStatus(opt.value);
                        setFeedbackError("");
                      }}
                      className="sr-only"
                    />
                    {opt.label}
                  </label>
                );
              })}
            </div>
          </fieldset>

          <TextareaField
            id="acceptanceFeedback"
            label="Góp ý thực tiễn"
            required={status !== "APPROVED"}
            rows={5}
            placeholder="Nhận xét về mức độ đáp ứng nghiệp vụ, chất lượng sản phẩm hoặc nội dung cần bổ sung"
            value={feedback}
            onChange={(e) => {
              setFeedback(e.target.value);
              if (feedbackError) setFeedbackError("");
            }}
            error={feedbackError}
          />

          {error && (
            <p
              role="alert"
              className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700"
            >
              {error}
            </p>
          )}

          <div className="mt-auto flex items-center justify-end gap-2.5 border-t border-border pt-4">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={saving}
            >
              Hủy bỏ
            </Button>
            <Button type="submit" loading={saving}>
              Lưu nghiệm thu
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
