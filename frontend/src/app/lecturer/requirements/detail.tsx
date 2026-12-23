import { useState } from "react";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { TextareaField } from "@/components/ui/form-field";
import { StatusBadge } from "@/components/ui/status-badge";
import { apiClient, ApiClientError } from "@/lib/api-client";
import { dateLabel, message, type Detail } from "./requirements";

export function RequirementDetail({
  canReceive,
  item,
  onReceived,
  onBack,
}: {
  canReceive: boolean;
  item: Detail;
  onReceived: () => void;
  onBack: () => void;
}) {
  const [notes, setNotes] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [fieldError, setFieldError] = useState("");
  const [confirming, setConfirming] = useState(false);
  function requestConfirmation() {
    if (saving || !item.registrationOpen || item.receivedByCurrentLecturer)
      return;
    if (notes.length > 2000) {
      setFieldError("Ghi chú không được vượt quá 2000 ký tự");
      return;
    }
    setConfirming(true);
  }
  async function receive() {
    if (!canReceive || !confirming || saving) return;
    setSaving(true);
    setError("");
    try {
      await apiClient.post("/requirements/" + item.id + "/receive", {
        notes: notes.trim() || null,
      });
      onReceived();
    } catch (err) {
      const field = err instanceof ApiClientError && err.getFieldError("notes");
      if (field) setFieldError(field);
      else setError(message(err));
      setConfirming(false);
      setSaving(false);
    }
  }
  return (
    <div className="space-y-4 text-sm wrap-anywhere">
      <Button disabled={confirming} variant="outline" onClick={onBack}>
        ← Quay lại danh sách
      </Button>
      <Card className="space-y-4 p-6">
        <div className="flex flex-wrap items-center gap-3">
          <StatusBadge status={item.status} />
          {item.domainTag}
        </div>
        <h2 className="text-xl font-bold text-ocean-dark">{item.title}</h2>
        <div className="rounded-xl bg-surface-muted p-4">
          <strong>{item.companyName}</strong> {item.companyWebsite}
          <p>{item.companyDescription}</p>
        </div>
        <h3 className="font-semibold">Mục tiêu</h3>
        <p className="whitespace-pre-wrap">{item.objective}</p>
        <h3 className="font-semibold">Mô tả dự án</h3>
        <p className="whitespace-pre-wrap">{item.description}</p>
        {item.techStack && (
          <p>
            <strong>Công nghệ</strong> · {item.techStack}
          </p>
        )}
        <div className="flex flex-wrap gap-4">
          <span>Hạn đăng ký · {dateLabel(item.registrationDeadline)}</span>
          <span>Hạn dự án · {dateLabel(item.overallDeadline)}</span>
        </div>
      </Card>
      <Card className="space-y-4 p-6">
        <h3 className="text-lg font-semibold">
          Mốc dự án gốc ({item.milestones.length})
        </h3>
        {!item.milestones.length && <p>Chưa có mốc dự án.</p>}
        <ol className="space-y-4">
          {item.milestones.map((m, i) => (
            <li key={m.id} className="border-l-4 border-primary pl-4">
              <strong>
                {i + 1}. {m.title}
              </strong>{" "}
              · Sau {m.dueOffsetDays} ngày
              <p className="mt-1 whitespace-pre-wrap">
                {m.deliverableDescription}
              </p>
            </li>
          ))}
        </ol>
      </Card>
      {item.receivedByCurrentLecturer ? (
        <StatusBadge status="RECEIVED" />
      ) : !item.registrationOpen ? (
        <p>Đã đóng đăng ký</p>
      ) : (
        canReceive && (
          <Card className="space-y-4 p-6">
            <TextareaField
              id="notes"
              label="Ghi chú tiếp nhận (không bắt buộc)"
              value={notes}
              disabled={confirming}
              onChange={(e) => {
                setNotes(e.target.value);
                setFieldError("");
              }}
              error={fieldError}
            />
            {error && (
              <p role="alert" className="text-red-700">
                {error}
              </p>
            )}
            <Button disabled={confirming} onClick={requestConfirmation}>
              Tiếp nhận yêu cầu
            </Button>
            <ConfirmDialog
              open={confirming}
              title="Tiếp nhận yêu cầu?"
              description={item.title}
              variant="primary"
              loading={saving}
              onCancel={() => setConfirming(false)}
              onConfirm={receive}
            />
          </Card>
        )
      )}
    </div>
  );
}
