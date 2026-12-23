import { useState, type FormEvent } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuth } from "@/contexts/auth-context";
import { Button } from "@/components/ui/button";
import { InputField, SelectField } from "@/components/ui/form-field";
import { Dialog } from "./dialog";
import {
  blocked,
  inviteError,
  positiveId,
  message,
  type Group,
  type Invitation,
  type AssignmentRef,
} from "./model";

type Props = {
  close: () => void;
  update: (group: Group, notice: string) => void;
};
export function CreateGroup({
  options,
  groups,
  initial,
  update,
  close,
}: Props & { options: AssignmentRef[]; groups: Group[]; initial?: number }) {
  const { user, hasPermission } = useAuth();
  const [choice, setChoice] = useState(initial ? String(initial) : "");
  const [manual, setManual] = useState("");
  const [name, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [attempted, setAttempted] = useState(false);
  const assignmentId = positiveId(choice || manual);
  const duplicate = groups.some(
    (g) => g.assignmentId === assignmentId && g.status === "ACTIVE"
  );
  const nameError = !name.trim()
    ? "Nhập tên nhóm."
    : name.trim().length > 150
      ? "Tên nhóm tối đa 150 ký tự."
      : "";
  async function create(e: FormEvent) {
    e.preventDefault();
    if (busy || !user || !hasPermission("GROUP_MANAGE")) return;
    setAttempted(true);
    setError("");
    if (!assignmentId || duplicate || nameError) return;
    setBusy(true);
    try {
      const memberships = await apiClient.get<Group[]>(
        "/groups/my?assignmentId=" + assignmentId
      );
      const current = memberships.find(
        (g) => g.assignmentId === assignmentId && g.status === "ACTIVE"
      );
      if (current) {
        update(current, "Bạn đã có nhóm trong bài tập này.");
        return;
      }
      const created = await apiClient.post<Group>("/groups", {
        assignmentId,
        name: name.trim(),
      });
      update(created, "Đã tạo nhóm " + created.name + ".");
    } catch (err) {
      setError(message(err));
      setBusy(false);
    }
  }
  return (
    <Dialog title="Tạo nhóm mới" busy={busy} close={close}>
      <form onSubmit={create} noValidate className="space-y-4">
        {options.length > 0 && (
          <SelectField
            label="Bài tập"
            id="task"
            value={choice}
            disabled={busy}
            onChange={(e) => {
              setChoice(e.target.value);
              setError("");
            }}
          >
            <option value="">Nhập ID bài tập khác</option>
            {options.map((a) => (
              <option key={a.assignmentId} value={a.assignmentId}>
                {a.classCode} · {a.assignmentTitle}
              </option>
            ))}
          </SelectField>
        )}
        {!choice && (
          <InputField
            id="assignmentId"
            label="ID bài tập"
            inputMode="numeric"
            placeholder="ID do giảng viên cung cấp"
            disabled={busy}
            value={manual}
            onChange={(e) => {
              setManual(e.target.value);
              setError("");
            }}
            error={
              attempted && !assignmentId ? "Nhập ID bài tập hợp lệ." : undefined
            }
          />
        )}
        {duplicate && (
          <p role="alert" className="text-sm text-red-700">
            Bạn đã có nhóm trong bài tập này.
          </p>
        )}
        <InputField
          id="name"
          label="Tên nhóm"
          value={name}
          disabled={busy}
          onChange={(e) => {
            setName(e.target.value);
            setError("");
          }}
          error={attempted ? nameError : undefined}
        />
        {error && (
          <p role="alert" className="text-sm text-red-700">
            {error}
          </p>
        )}
        <Button type="submit" disabled={duplicate} loading={busy}>
          Tạo nhóm
        </Button>
      </form>
    </Dialog>
  );
}

export function Invite({ group, update, close }: Props & { group: Group }) {
  const { user, hasPermission } = useAuth();
  const [raw, setRaw] = useState("");
  const [hours, setHours] = useState("72");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [invalid, setInvalid] = useState("");
  const [attempted, setAttempted] = useState(false);
  const duration = Number(hours);
  const badHours =
    !Number.isInteger(duration) || duration < 1 || duration > 168;
  async function invite(e: FormEvent) {
    e.preventDefault();
    if (busy || !user || !hasPermission("GROUP_MANAGE")) return;
    const id = positiveId(raw);
    const reason = blocked(group, user.id);
    const field = inviteError(group, user.id, id);
    setError(reason);
    setInvalid(field);
    setAttempted(true);
    if (reason || field || badHours) return;
    setBusy(true);
    try {
      const current = await apiClient.get<Group>("/groups/" + group.id);
      const conflict =
        blocked(current, user.id) || inviteError(current, user.id, id);
      if (conflict) {
        update(current, conflict);
        return;
      }
      const invitation = await apiClient.post<Invitation>(
        "/groups/" + group.id + "/invitations",
        { invitedStudentId: id, expiresInHours: duration }
      );
      update(
        {
          ...current,
          pendingInvitations: [invitation, ...current.pendingInvitations],
        },
        "Đã gửi lời mời đến " + invitation.invitedStudentName + "."
      );
    } catch (err) {
      setError("Chưa gửi được lời mời. " + message(err));
      setBusy(false);
    }
  }
  return (
    <Dialog title="Mời thành viên" busy={busy} close={close}>
      <p className="wrap-anywhere font-semibold">
        {group.name} · {group.classCode}
      </p>
      <form className="space-y-4" onSubmit={invite} noValidate>
        <InputField
          label="ID tài khoản nội bộ của sinh viên"
          id="studentId"
          inputMode="numeric"
          placeholder="Không dùng mã sinh viên hoặc email"
          tooltip="Bạn cùng lớp có thể xem ID tài khoản của mình trên trang Nhóm của tôi."
          value={raw}
          disabled={busy}
          onChange={(e) => {
            setRaw(e.target.value);
            setInvalid("");
            setError("");
          }}
          error={invalid}
        />
        <InputField
          label="Thời hạn lời mời (giờ)"
          id="hours"
          type="number"
          min={1}
          max={168}
          value={hours}
          disabled={busy}
          onChange={(e) => setHours(e.target.value)}
          error={
            attempted && badHours
              ? "Nhập số giờ nguyên từ 1 đến 168."
              : undefined
          }
        />
        {error && (
          <p role="alert" className="text-sm text-red-700">
            {error}
          </p>
        )}
        <Button type="submit" loading={busy}>
          {error ? "Thử lại" : "Gửi lời mời"}
        </Button>
      </form>
    </Dialog>
  );
}
