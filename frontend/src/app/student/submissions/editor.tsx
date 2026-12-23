import { useEffect, useRef, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { InputField, TextareaField } from "@/components/ui/form-field";
import { useAuth } from "@/contexts/auth-context";
import { apiClient } from "@/lib/api-client";
import {
  blocked,
  dateLabel,
  failure,
  member,
  message,
  milestonesPath,
  type Group,
  type Milestone,
  type Submission,
} from "./model";
import { fileError, upload } from "./storage";

export interface Attempt {
  fileId: number;
  idempotencyKey: string;
  note: string | null;
  filename: string;
}
interface Props {
  group: Group;
  m: Milestone;
  mode: "progress" | "submit";
  close: () => void;
  complete: (notice: string) => void;
  attempt?: Attempt;
  remember: (value?: Attempt) => void;
}
export function Editor({
  group,
  m,
  mode,
  close,
  complete,
  attempt,
  remember,
}: Props) {
  const { user, hasPermission } = useAuth();
  const dialog = useRef<HTMLDialogElement>(null);
  const progress = mode === "progress";
  const retry = progress ? undefined : attempt;
  const [percent, setPercent] = useState(String(m.progressPercent));
  const [note, setNote] = useState(
    progress ? (m.progressNote ?? "") : (retry?.note ?? "")
  );
  const [file, setFile] = useState<File>();
  const [stage, setStage] = useState("");
  const [error, setError] = useState("");
  const [checked, setChecked] = useState(false);
  const busy = !!stage;
  const invalid =
    percent.trim() === "" ||
    !Number.isInteger(Number(percent)) ||
    Number(percent) < 0 ||
    Number(percent) > 100;
  const noteError = note.length > 2000 ? "Ghi chú tối đa 2000 ký tự." : "";
  useEffect(() => {
    const el = dialog.current!;
    if (el.showModal) el.showModal();
    else el.open = true;
    return () => el.close?.();
  }, []);
  async function save(event: FormEvent) {
    event.preventDefault();
    if (busy) return;
    setChecked(true);
    setError("");
    if (noteError || (progress ? invalid : !retry && fileError(file))) return;
    if (
      !user ||
      user.role !== "STUDENT" ||
      !hasPermission("GROUP_MANAGE") ||
      !hasPermission("SUBMISSION_MANAGE") ||
      !member(group, user.id)
    ) {
      setError("Bạn không có quyền thực hiện thao tác này.");
      return;
    }
    const path = "/milestones/" + m.milestoneId;
    const text = note.trim() || null;
    try {
      if (progress) {
        setStage("Đang lưu tiến độ…");
        await apiClient.patch(path + "/progress", {
          progressPercent: Number(percent),
          note: text,
        });
        complete("Đã cập nhật tiến độ.");
        return;
      }
      if (group.leaderUserId !== user.id)
        throw failure("Chỉ trưởng nhóm được nộp bài.");
      setStage("Đang kiểm tra quyền và lượt nộp…");
      const [latest, rows] = await Promise.all([
        apiClient.get<Group>("/groups/" + group.id),
        apiClient.get<Milestone[]>(milestonesPath(group.id)),
      ]);
      if (
        latest.id !== group.id ||
        !member(latest, user.id) ||
        latest.leaderUserId !== user.id
      )
        throw failure("Bạn không còn là trưởng nhóm đang hoạt động.");
      const current = rows.find((r) => r.milestoneId === m.milestoneId);
      if (!current) throw failure("Không tìm thấy mốc. Vui lòng tải lại.");
      // A lost response can hide a completed submission, including the final allowed version.
      const saved =
        retry &&
        current.submissions.find(
          (s) =>
            s.idempotencyKey === retry.idempotencyKey &&
            s.fileId === retry.fileId
        );
      if (saved) {
        remember();
        complete("Đã ghi nhận phiên bản v" + saved.versionNumber + ".");
        return;
      }
      const reason = blocked(current, Date.now());
      if (reason) throw failure(reason);
      let pending = retry;
      if (!pending) {
        if (!file) throw failure("Chọn tệp sản phẩm.");
        if (!crypto.randomUUID || !crypto.subtle)
          throw failure("Cần HTTPS hoặc localhost để nộp tệp.");
        const idempotencyKey = crypto.randomUUID();
        const fileId = await upload(file, setStage);
        pending = { fileId, idempotencyKey, note: text, filename: file.name };
        remember(pending);
      }
      if (blocked(current, Date.now())) throw failure("Đã quá hạn nộp bài.");
      setStage("Đang nộp sản phẩm…");
      const { fileId, idempotencyKey } = pending;
      const result = await apiClient.post<Submission>(path + "/submissions", {
        fileId,
        note: pending.note,
        idempotencyKey,
      });
      if (!result?.versionNumber)
        throw failure("Chưa nhận được số phiên bản. Vui lòng kiểm tra lại.");
      remember();
      complete("Đã nộp phiên bản v" + result.versionNumber + ".");
    } catch (e) {
      setError(message(e));
      setStage("");
    }
  }
  const title = progress ? "Cập nhật tiến độ" : "Nộp sản phẩm";
  return (
    <dialog
      ref={dialog}
      aria-label={title}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
      className="m-auto max-h-[90dvh] w-11/12 max-w-lg overflow-auto rounded-2xl bg-surface p-6 text-foreground shadow-xl backdrop:bg-slate-900/50"
    >
      <form
        className="space-y-4 text-sm wrap-anywhere"
        onSubmit={save}
        noValidate
      >
        <h2 className="text-xl font-bold text-ocean">{title}</h2>
        <strong>
          {group.name} · {m.title}
        </strong>
        <p>
          Hạn nộp · {dateLabel(m.dueAt)} · Còn {m.remainingSubmissions} lượt
        </p>
        {progress ? (
          <>
            <InputField
              id="percent"
              label="Tiến độ (%)"
              type="number"
              min={0}
              max={100}
              value={percent}
              onChange={(e) => setPercent(e.target.value)}
              disabled={busy}
              error={
                invalid && checked ? "Nhập số nguyên từ 0 đến 100." : undefined
              }
            />
            <input
              type="range"
              aria-label="Kéo để điều chỉnh tiến độ"
              className="w-full accent-primary"
              value={invalid ? 0 : percent}
              disabled={busy}
              onChange={(e) => setPercent(e.target.value)}
            />
          </>
        ) : retry ? (
          <div className="space-y-2 rounded-xl bg-surface-muted p-3">
            <strong>{retry.filename}</strong>
            <p>
              Tệp đã được xác nhận. Thử lại sẽ kiểm tra lịch sử và dùng lại tệp
              này.
            </p>
            <Button
              size="sm"
              variant="outline"
              disabled={busy}
              onClick={() => {
                remember();
                setError("");
                setFile(undefined);
                setChecked(false);
              }}
            >
              Chọn tệp khác
            </Button>
          </div>
        ) : (
          <div className="space-y-2">
            <label className="font-medium" htmlFor="file">
              Tệp sản phẩm (PDF, ZIP, DOCX · tối đa 50 MiB)
            </label>
            <input
              type="file"
              id="file"
              disabled={busy}
              className="w-full rounded-xl border border-border p-3 file:mr-2 file:rounded-full file:bg-ocean file:px-3 file:py-2 file:text-white"
              accept=".pdf,.zip,.docx"
              onChange={(e) => {
                setFile(e.target.files?.[0]);
                setError("");
                setChecked(true);
              }}
            />
            {checked && fileError(file) && (
              <p className="text-red-700">{fileError(file)}</p>
            )}
          </div>
        )}
        <TextareaField
          id="note"
          label={progress ? "Ghi chú tiến độ" : "Ghi chú bài nộp"}
          value={note}
          onChange={(e) => setNote(e.target.value)}
          disabled={busy || !!retry}
          error={noteError}
        />
        {error && (
          <p role="alert" className="text-red-700">
            {error}
          </p>
        )}
        {busy && <p role="status">{stage}</p>}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="outline" disabled={busy} onClick={close}>
            Đóng
          </Button>
          <Button type="submit" loading={busy}>
            {progress ? "Lưu tiến độ" : retry ? "Thử lại bước nộp" : "Nộp bài"}
          </Button>
        </div>
      </form>
    </dialog>
  );
}
