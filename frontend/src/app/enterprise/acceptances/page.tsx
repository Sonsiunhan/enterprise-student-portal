"use client";

import { useEffect, useMemo, useState } from "react";
import { ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { SelectField } from "@/components/ui/form-field";
import { PageHeader } from "@/components/ui/page-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { AcceptanceDrawer } from "./acceptance-drawer";
import {
  formatDateTime,
  formatFileSize,
  getMilestoneSubmissions,
  listMyRequirementsForAcceptance,
  requestSubmissionDownloadUrl,
  type AcceptanceDetail,
  type EnterpriseSubmissionItem,
  type RequirementSummary,
} from "./acceptances";

export default function EnterpriseAcceptancesPage() {
  const [requirements, setRequirements] = useState<RequirementSummary[]>([]);
  const [selectedReqId, setSelectedReqId] = useState<string>("");
  const [selectedMilestoneId, setSelectedMilestoneId] = useState<string>("");
  const [loadingReqs, setLoadingReqs] = useState(true);

  const [submissions, setSubmissions] = useState<EnterpriseSubmissionItem[]>(
    []
  );
  const [loadingSubs, setLoadingSubs] = useState(false);
  const [downloadingId, setDownloadingId] = useState<number | null>(null);
  const [activeItem, setActiveItem] = useState<EnterpriseSubmissionItem | null>(
    null
  );
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    listMyRequirementsForAcceptance()
      .then((list) => {
        if (!active) return;
        setRequirements(list);
        if (list.length > 0) {
          const firstReq = list[0];
          setSelectedReqId(String(firstReq.id));
          const sortedMs = [...(firstReq.milestones ?? [])].sort(
            (a, b) => a.orderIndex - b.orderIndex
          );
          if (sortedMs.length > 0) {
            setSelectedMilestoneId(String(sortedMs[0].id));
          }
        }
      })
      .catch((err) => {
        if (!active) return;
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách yêu cầu dự án."
        );
      })
      .finally(() => {
        if (active) setLoadingReqs(false);
      });

    return () => {
      active = false;
    };
  }, []);

  const currentRequirement = useMemo(
    () => requirements.find((r) => String(r.id) === selectedReqId) ?? null,
    [requirements, selectedReqId]
  );

  const currentMilestones = useMemo(
    () =>
      [...(currentRequirement?.milestones ?? [])].sort(
        (a, b) => a.orderIndex - b.orderIndex
      ),
    [currentRequirement]
  );

  useEffect(() => {
    let active = true;
    const msId = Number(selectedMilestoneId);
    if (!Number.isInteger(msId) || msId <= 0) {
      Promise.resolve().then(() => {
        if (!active) return;
        setSubmissions([]);
        setLoadingSubs(false);
      });
      return () => {
        active = false;
      };
    }

    getMilestoneSubmissions(msId)
      .then((list) => {
        if (!active) return;
        setSubmissions(list ?? []);
        setError("");
      })
      .catch((err) => {
        if (!active) return;
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách bài nộp của mốc này."
        );
      })
      .finally(() => {
        if (active) setLoadingSubs(false);
      });

    return () => {
      active = false;
    };
  }, [selectedMilestoneId]);

  function handleSelectRequirement(nextReqId: string) {
    setSelectedReqId(nextReqId);
    const req = requirements.find((r) => String(r.id) === nextReqId);
    const sorted = [...(req?.milestones ?? [])].sort(
      (a, b) => a.orderIndex - b.orderIndex
    );
    const firstMs = sorted[0] ? String(sorted[0].id) : "";
    setSelectedMilestoneId(firstMs);
    if (firstMs) setLoadingSubs(true);
  }

  function handleSelectMilestone(nextMsId: string) {
    setSelectedMilestoneId(nextMsId);
    if (nextMsId) setLoadingSubs(true);
  }

  async function handleDownload(fileId: number) {
    if (downloadingId !== null) return;
    setDownloadingId(fileId);
    setError("");
    try {
      const ticket = await requestSubmissionDownloadUrl(fileId);
      window.open(ticket.downloadUrl, "_blank", "noopener,noreferrer");
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể tạo liên kết tải tệp sản phẩm."
      );
    } finally {
      setDownloadingId(null);
    }
  }

  function handleAcceptanceSaved(
    submissionId: number,
    saved: AcceptanceDetail
  ) {
    setSubmissions((prev) =>
      prev.map((item) =>
        item.submission.id === submissionId
          ? { ...item, acceptance: saved }
          : item
      )
    );
    setNotice("Đã lưu kết quả nghiệm thu và gửi thông báo cho nhóm sinh viên.");
    setActiveItem(null);
  }

  const evaluatedCount = submissions.filter(
    (s) => s.acceptance !== null
  ).length;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Nghiệm thu sản phẩm"
        stats={[
          { label: "Yêu cầu", value: String(requirements.length) },
          { label: "Nhóm đã nộp", value: String(submissions.length) },
          { label: "Đã nghiệm thu", value: String(evaluatedCount) },
        ]}
      />

      <Card>
        <CardContent className="grid gap-4 sm:grid-cols-2">
          <SelectField
            id="requirementSelect"
            label="Yêu cầu dự án"
            disabled={loadingReqs || requirements.length === 0}
            value={selectedReqId}
            onChange={(e) => handleSelectRequirement(e.target.value)}
          >
            {requirements.length === 0 ? (
              <option value="">Chưa có yêu cầu nào</option>
            ) : (
              requirements.map((req) => (
                <option key={req.id} value={String(req.id)}>
                  {req.title}
                </option>
              ))
            )}
          </SelectField>

          <SelectField
            id="milestoneSelect"
            label="Mốc dự án"
            disabled={loadingReqs || currentMilestones.length === 0}
            value={selectedMilestoneId}
            onChange={(e) => handleSelectMilestone(e.target.value)}
          >
            {currentMilestones.length === 0 ? (
              <option value="">Chưa có mốc dự án</option>
            ) : (
              currentMilestones.map((ms) => (
                <option key={ms.id} value={String(ms.id)}>
                  Mốc {ms.orderIndex}: {ms.title}
                </option>
              ))
            )}
          </SelectField>
        </CardContent>
      </Card>

      {notice && (
        <p
          role="status"
          className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-sm text-emerald-800"
        >
          {notice}
        </p>
      )}

      {error && (
        <p
          role="alert"
          className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700"
        >
          {error}
        </p>
      )}

      {loadingReqs || loadingSubs ? (
        <div
          aria-label="Đang tải danh sách bài nộp"
          className="grid gap-4 sm:grid-cols-2"
        >
          {[1, 2].map((k) => (
            <div
              key={k}
              className="h-48 animate-pulse rounded-2xl border border-border bg-ocean-soft/70"
            />
          ))}
        </div>
      ) : submissions.length === 0 ? (
        <EmptyState title="Hiện chưa có bài nộp nào ở mốc dự án này." />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {submissions.map((item) => {
            const { submission, acceptance } = item;
            return (
              <Card
                key={submission.id}
                className="flex flex-col justify-between"
              >
                <CardContent className="flex flex-1 flex-col gap-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h2 className="text-base font-bold text-ocean-dark">
                        {item.groupName}
                      </h2>
                      <p className="mt-0.5 text-xs text-muted">
                        Nộp bởi {submission.submittedByName} ·{" "}
                        {formatDateTime(submission.submittedAt)}
                      </p>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <span className="inline-flex rounded-full bg-ocean-soft px-2.5 py-0.5 text-xs font-bold text-ocean-dark">
                        v{submission.versionNumber}
                      </span>
                      {acceptance ? (
                        <StatusBadge status={acceptance.status} />
                      ) : (
                        <span className="inline-flex rounded-full border border-border bg-surface-muted px-2.5 py-0.5 text-xs font-medium text-muted">
                          Chưa nghiệm thu
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="rounded-xl border border-border/80 bg-surface-muted/70 px-3.5 py-2.5 text-xs">
                    <p className="truncate font-semibold text-ocean-dark">
                      {submission.originalFilename}
                    </p>
                    <p className="mt-1 text-muted">
                      {formatFileSize(submission.sizeBytes)} · SHA-256:{" "}
                      <span className="font-mono">
                        {submission.sha256Hash.slice(0, 12)}...
                      </span>
                    </p>
                  </div>

                  {submission.note && (
                    <p className="text-sm text-foreground">
                      <span className="font-semibold text-ocean-dark">
                        Ghi chú nhóm:
                      </span>{" "}
                      {submission.note}
                    </p>
                  )}

                  {acceptance && (
                    <div className="rounded-lg bg-primary-soft/60 px-3 py-2 text-xs text-ocean-dark">
                      <p className="font-semibold">
                        Kết quả nghiệm thu (
                        {formatDateTime(acceptance.evaluatedAt)})
                      </p>
                      {acceptance.feedback && (
                        <p className="mt-0.5 text-foreground">
                          {acceptance.feedback}
                        </p>
                      )}
                    </div>
                  )}

                  <div className="mt-auto flex flex-wrap items-center justify-end gap-2 border-t border-border/70 pt-3">
                    <Button
                      variant="ocean"
                      className="h-8 px-4 text-xs"
                      loading={downloadingId === submission.fileId}
                      onClick={() => handleDownload(submission.fileId)}
                    >
                      Tải tệp sản phẩm
                    </Button>
                    <Button
                      variant="primary"
                      className="h-8 px-4 text-xs"
                      onClick={() => setActiveItem(item)}
                    >
                      {acceptance ? "Cập nhật nghiệm thu" : "Nghiệm thu"}
                    </Button>
                  </div>
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}
      {activeItem && (
        <AcceptanceDrawer
          item={activeItem}
          onClose={() => setActiveItem(null)}
          onSaved={handleAcceptanceSaved}
        />
      )}
    </div>
  );
}
