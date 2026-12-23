import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";
import { EmptyState } from "@/components/ui/empty-state";
import { apiClient } from "@/lib/api-client";
import { time, errorText, type Result, type ResultVersion } from "./model";

interface Submission {
  id: number;
  groupId: number;
  assignmentMilestoneId: number;
  versionNumber: number;
  fileId: number;
  originalFilename: string;
  submittedAt: string;
  sizeBytes: number;
}
interface Workspace {
  milestoneId: number;
  submissions: Submission[];
}

function FileInfo({ file }: { file: Submission }) {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState("");
  async function download() {
    if (busy) return;
    setBusy(true);
    setFailed("");
    try {
      const { downloadUrl } = await apiClient.get<{ downloadUrl: string }>(
        "/files/" + file.fileId + "/download-url"
      );
      if (!/^https?:\/\//i.test(downloadUrl)) throw new Error();
      const link = document.createElement("a");
      link.href = downloadUrl;
      link.download = file.originalFilename;
      link.rel = "noreferrer";
      document.body.appendChild(link);
      link.click();
      link.remove();
    } catch (error) {
      setFailed(errorText(error));
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="flex flex-wrap items-center gap-3 text-sm">
      <div className="mr-auto min-w-0">
        <p className="font-medium wrap-anywhere">{file.originalFilename}</p>
        <p className="text-muted">
          {file.sizeBytes.toLocaleString("vi-VN")} byte · Nộp lúc{" "}
          {time(file.submittedAt)}
        </p>
      </div>
      <Button variant="outline" size="sm" loading={busy} onClick={download}>
        Tải tệp
      </Button>
      {failed && (
        <p role="alert" className="text-red-700">
          {failed}
        </p>
      )}
    </div>
  );
}

function Comparison({ row }: { row?: ResultVersion }) {
  const grade = row?.grade,
    acceptance = row?.acceptance;
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <Card className="min-w-0 space-y-3 p-5">
        <h4 className="font-semibold text-ocean">Điểm giảng viên</h4>
        {grade ? (
          <>
            <div className="flex flex-wrap items-center gap-3">
              <strong className="text-3xl font-bold text-ocean-dark">
                {grade.score.toLocaleString("vi-VN", {
                  minimumFractionDigits: 1,
                  maximumFractionDigits: 2,
                })}
                <span className="text-lg text-muted"> / 10</span>
              </strong>
              <StatusBadge status="GRADE_PUBLISHED" />
            </div>
            {grade.comment && (
              <p className="whitespace-pre-wrap wrap-anywhere">
                {grade.comment}
              </p>
            )}
            {grade.publishedAt && (
              <p className="text-xs text-muted">
                Công bố · {time(grade.publishedAt)}
              </p>
            )}
          </>
        ) : (
          <StatusBadge status="GRADE_DRAFT" />
        )}
      </Card>
      <Card className="min-w-0 space-y-3 p-5">
        <h4 className="font-semibold text-ocean">Nghiệm thu doanh nghiệp</h4>
        {acceptance ? (
          <>
            <StatusBadge status={acceptance.status} />
            {acceptance.feedback && (
              <p className="whitespace-pre-wrap wrap-anywhere">
                {acceptance.feedback}
              </p>
            )}
            {acceptance.evaluatedAt && (
              <p className="text-xs text-muted">
                Đánh giá · {time(acceptance.evaluatedAt)}
              </p>
            )}
          </>
        ) : (
          <p className="text-muted">Chưa nghiệm thu</p>
        )}
      </Card>
    </div>
  );
}

export function Results({
  rows,
  groupId,
}: {
  rows: Result[];
  groupId: number;
}) {
  const [files, setFiles] = useState<Submission[]>();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  async function showFiles() {
    if (loading) return;
    setLoading(true);
    setError("");
    try {
      const work = await apiClient.get<Workspace[]>(
        "/groups/" + groupId + "/milestones"
      );
      setFiles(
        work.flatMap((m) =>
          m.submissions.filter(
            (s) =>
              s.groupId === groupId && s.assignmentMilestoneId === m.milestoneId
          )
        )
      );
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }
  const evaluated = rows.some((row) => row.versions.length > 0);
  return (
    <div className="space-y-6 text-sm">
      {evaluated ? (
        <div className="flex flex-wrap items-center justify-between gap-2">
          <strong className="text-ocean">{rows.length} mốc đánh giá</strong>
          {!files && (
            <Button
              size="sm"
              variant="outline"
              loading={loading}
              onClick={showFiles}
            >
              {error ? "Thử lại" : "Xem thông tin tệp"}
            </Button>
          )}
          {error && (
            <p role="alert" className="text-red-700">
              {error}
            </p>
          )}
        </div>
      ) : (
        <EmptyState title="Nhóm chưa có kết quả đánh giá" />
      )}
      {rows.map(({ milestone, versions }) => (
        <section
          key={milestone.id}
          aria-label={milestone.title}
          className="space-y-4"
        >
          <h2 className="border-l-4 border-primary pl-3 text-lg font-bold text-ocean-dark wrap-anywhere">
            Mốc {milestone.orderIndex} · {milestone.title}
          </h2>
          {!versions.length && <Comparison />}
          {versions.map((row) => {
            const file = files?.find(
              (s) =>
                s.assignmentMilestoneId === milestone.id &&
                s.id === row.submissionId &&
                s.versionNumber === row.versionNumber
            );
            return (
              <article
                key={row.submissionId + ":" + row.versionNumber}
                aria-label={"Phiên bản " + row.versionNumber}
                className="space-y-3"
              >
                <h3 className="font-semibold text-ocean">
                  Phiên bản {row.versionNumber}
                </h3>
                {file ? (
                  <FileInfo file={file} />
                ) : (
                  files && <p>Không tìm thấy tệp tương ứng.</p>
                )}
                <Comparison row={row} />
              </article>
            );
          })}
        </section>
      ))}
    </div>
  );
}
