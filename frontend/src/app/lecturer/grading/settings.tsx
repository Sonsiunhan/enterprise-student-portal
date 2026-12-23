import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { InputField, TextareaField } from "@/components/ui/form-field";
import { Modal } from "./shared";
import {
  dateLabel,
  limitBody,
  message,
  type Assignment,
  type Milestone,
} from "./model";

export function Settings({
  mode,
  task,
  m,
  close,
  update,
}: {
  mode: "limit" | "deadline";
  task: Assignment;
  m: Milestone;
  close: () => void;
  update: (task: Assignment, notice: string) => void;
}) {
  const deadline = mode === "deadline";
  const [value, setValue] = useState(deadline ? "" : String(m.maxSubmissions));
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState("");
  const [invalid, setInvalid] = useState("");
  async function save() {
    if (busy) return;
    setFailure("");
    setInvalid("");
    const time = Date.parse(value),
      limit = Number(value);
    if (
      deadline &&
      (!Number.isFinite(time) ||
        time <= Math.max(Date.now(), Date.parse(m.dueAt)))
    ) {
      setInvalid("Hạn mới phải sau hạn hiện tại và trong tương lai.");
      return;
    }
    if (
      !deadline &&
      (!Number.isInteger(limit) || limit < 1 || limit > 2147483647)
    ) {
      setInvalid("Nhập số nguyên dương hợp lệ.");
      return;
    }
    if (reason.length > 500) return;
    setBusy(true);
    try {
      if (deadline) {
        const next = await apiClient.patch<Milestone>(
          "/lecturer/milestones/" + m.id + "/deadline",
          {
            newDueAt: new Date(time).toISOString(),
            reason: reason.trim() || null,
          }
        );
        update(
          {
            ...task,
            milestones: task.milestones.map((row) =>
              row.id === m.id ? next : row
            ),
          },
          "Đã gia hạn mốc."
        );
      } else {
        const path = "/lecturer/assignments/" + task.id;
        const latest = await apiClient.get<Assignment>(path);
        const target = latest.milestones.find((row) => row.id === m.id);
        if (
          latest.status !== "ACTIVE" ||
          !target ||
          target.maxSubmissions !== m.maxSubmissions
        ) {
          setFailure("Bài tập đã thay đổi. Vui lòng tải lại trước khi sửa.");
          return;
        }
        const result = await apiClient.put<Assignment>(
          path,
          limitBody(latest, m.id, limit)
        );
        update(result, "Đã cập nhật lượt nộp.");
      }
    } catch (e) {
      setFailure(message(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <Modal
      title={deadline ? "Gia hạn mốc" : "Điều chỉnh lượt nộp"}
      busy={busy}
      close={close}
    >
      <strong>{m.title}</strong>
      {deadline && <p>Hạn hiện tại · {dateLabel(m.dueAt)}</p>}
      <InputField
        label={deadline ? "Hạn nộp mới" : "Lượt nộp tối đa"}
        id="value"
        type={deadline ? "datetime-local" : "number"}
        min={deadline ? undefined : 1}
        value={value}
        error={invalid}
        disabled={busy}
        onChange={(e) => {
          setValue(e.target.value);
          setInvalid("");
        }}
      />
      {deadline && (
        <TextareaField
          id="reason"
          label="Lý do gia hạn"
          disabled={busy}
          value={reason}
          error={reason.length > 500 ? "Lý do tối đa 500 ký tự." : undefined}
          onChange={(e) => setReason(e.target.value)}
        />
      )}
      {failure && (
        <p role="alert" className="text-red-700">
          {failure}
        </p>
      )}
      <Button
        onClick={save}
        loading={busy}
        disabled={!deadline && Number(value) === m.maxSubmissions}
      >
        Lưu thay đổi
      </Button>
    </Modal>
  );
}
