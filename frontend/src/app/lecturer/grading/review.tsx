import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import {
  InputField,
  TextareaField,
  SelectField,
} from "@/components/ui/form-field";
import { StatusBadge } from "@/components/ui/status-badge";
import { apiClient } from "@/lib/api-client";
import { Modal } from "./shared";
import {
  dateLabel,
  message,
  type Review,
  type Group,
  type Grade,
} from "./model";
import { download } from "./report";

export function History({
  group,
  close,
  onGrade,
}: {
  group: Group;
  close: () => void;
  onGrade: (grade: Grade) => void;
}) {
  const [index, setIndex] = useState(0);
  const [busy, setBusy] = useState(false);
  return (
    <Modal title={group.groupName + " · Bài nộp"} busy={busy} close={close}>
      {group.progress?.note && <p>Tiến độ · {group.progress.note}</p>}
      <SelectField
        label="Lịch sử bài nộp"
        id="version"
        disabled={busy}
        value={index}
        onChange={(e) => setIndex(Number(e.target.value))}
      >
        {group.submissions.map(({ submission: s }, i) => (
          <option key={s.id} value={i}>
            Phiên bản {s.versionNumber} · {dateLabel(s.submittedAt)}
          </option>
        ))}
      </SelectField>
      <Evaluation
        key={group.submissions[index].submission.id}
        review={group.submissions[index]}
        name={group.groupName}
        onGrade={onGrade}
        setBusy={setBusy}
      />
    </Modal>
  );
}
function Evaluation({
  review,
  name,
  onGrade,
  setBusy,
}: {
  review: Review;
  name: string;
  onGrade: (grade: Grade) => void;
  setBusy: (v: boolean) => void;
}) {
  const { submission: s, grade } = review;
  const [score, setScore] = useState(String(grade?.score ?? ""));
  const [comment, setComment] = useState(grade?.comment ?? "");
  const [error, setError] = useState("");
  const [invalid, setInvalid] = useState("");
  const [action, setAction] = useState<"save" | "publish" | "file">();
  const [confirm, setConfirm] = useState(false);
  const [notice, setNotice] = useState("");
  const clean =
    grade &&
    score.trim() !== "" &&
    Number(score) === grade.score &&
    comment.trim() === (grade.comment ?? "");
  async function run(kind: "save" | "publish" | "file") {
    if (action) return;
    setNotice("");
    setError("");
    if (
      kind === "save" &&
      !/^(?:[0-9](?:\.\d{1,2})?|10(?:\.0{1,2})?)$/.test(score.trim())
    ) {
      setInvalid("Nhập điểm từ 0 đến 10, tối đa 2 chữ số thập phân.");
      return;
    }
    if (kind === "publish" && (!clean || !confirm)) return;
    setAction(kind);
    setBusy(true);
    try {
      if (kind === "file") {
        const ticket = await apiClient.get<{ downloadUrl: string }>(
          "/files/" + s.fileId + "/download-url"
        );
        const url = new URL(ticket.downloadUrl);
        if (!["https:", "http:"].includes(url.protocol)) throw new Error();
        download(ticket.downloadUrl, s.originalFilename);
        return;
      }
      const updated =
        kind === "save"
          ? await apiClient.post<Grade>(
              "/lecturer/submissions/" + s.id + "/grade",
              { score: Number(score), comment: comment.trim() || null }
            )
          : await apiClient.patch<Grade>(
              "/lecturer/evaluations/" + grade!.id + "/publish"
            );
      onGrade(updated);
      setScore(String(updated.score));
      setComment(updated.comment ?? "");
      setNotice(updated.published ? "Đã công bố điểm." : "Đã lưu nháp.");
    } catch (e) {
      setError(message(e));
    } finally {
      setAction(undefined);
      setConfirm(false);
      setBusy(false);
    }
  }
  return (
    <>
      <div className="space-y-2 rounded-xl bg-surface-muted p-4">
        <strong>{s.originalFilename}</strong>
        <p>
          {s.submittedByName} · {dateLabel(s.submittedAt)}
        </p>
        {s.note && <p className="whitespace-pre-wrap">{s.note}</p>}
        <Button
          variant="outline"
          size="sm"
          loading={action === "file"}
          disabled={!!action || confirm}
          onClick={() => run("file")}
        >
          Tải tệp
        </Button>
      </div>
      {grade && (
        <StatusBadge
          status={grade.published ? "GRADE_PUBLISHED" : "GRADE_DRAFT"}
        />
      )}
      <InputField
        id="score"
        type="number"
        min={0}
        max={10}
        step="0.01"
        label="Điểm học thuật"
        value={score}
        error={invalid}
        disabled={grade?.published || !!action || confirm}
        onChange={(e) => {
          setScore(e.target.value);
          setInvalid("");
          setNotice("");
        }}
      />
      <TextareaField
        id="comment"
        label="Nhận xét học thuật"
        value={comment}
        disabled={grade?.published || !!action || confirm}
        onChange={(e) => {
          setComment(e.target.value);
          setNotice("");
        }}
      />
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      {notice && <p role="status">{notice}</p>}
      {!grade?.published && (
        <div className="flex flex-wrap justify-end gap-2">
          <Button
            variant="ocean"
            disabled={!!action || confirm}
            loading={action === "save"}
            onClick={() => run("save")}
          >
            Lưu nháp
          </Button>
          <Button
            disabled={!clean || !!action || confirm}
            onClick={() => setConfirm(true)}
          >
            Công bố điểm
          </Button>
        </div>
      )}
      <ConfirmDialog
        open={confirm}
        title="Công bố điểm?"
        description={
          name +
          " · Phiên bản " +
          s.versionNumber +
          " · " +
          score +
          "/10. Không thể sửa điểm sau khi công bố."
        }
        variant="primary"
        loading={action === "publish"}
        onConfirm={() => run("publish")}
        onCancel={() => setConfirm(false)}
      />
    </>
  );
}
