import { useState } from "react";
import { Button } from "@/components/ui/button";
import { SelectField } from "@/components/ui/form-field";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useAuth } from "@/contexts/auth-context";
import { apiClient } from "@/lib/api-client";
import { message, type Group, type Invitation } from "./model";

export type Change =
  | {
      kind: "respond";
      invitation: Invitation;
      decision: "ACCEPTED" | "DECLINED";
    }
  | { kind: "transfer"; group: Group; member: Group["members"][number] }
  | { kind: "leave"; group: Group }
  | { kind: "disband"; group: Group };

export type Feedback = { text: string; error?: boolean };

function canChange(group: Group, userId: number) {
  return (
    group.status === "ACTIVE" &&
    !group.groupLocked &&
    group.members.some((m) => m.studentUserId === userId)
  );
}

export function Membership({
  group,
  userId,
  request,
}: {
  group: Group;
  userId: number;
  request: (change: Change) => void;
}) {
  const [target, setTarget] = useState("");
  if (!canChange(group, userId)) return null;
  if (group.leaderUserId !== userId)
    return (
      <Button
        variant="danger"
        onClick={() => request({ kind: "leave", group })}
      >
        Rời nhóm
      </Button>
    );
  if (group.memberCount === 1 && group.members.length === 1)
    return (
      <Button
        variant="danger"
        onClick={() => request({ kind: "disband", group })}
      >
        Giải tán nhóm
      </Button>
    );
  const candidates = group.members.filter((m) => m.studentUserId !== userId);
  const member = candidates.find((m) => String(m.studentUserId) === target);
  return (
    <div className="space-y-3 border-t border-border pt-4 text-sm">
      <p>Bạn cần chuyển quyền trưởng nhóm trước khi rời nhóm.</p>
      <div className="flex flex-wrap items-end gap-3">
        <div className="min-w-0 flex-auto">
          <SelectField
            id="newLeader"
            label="Trưởng nhóm mới"
            value={target}
            onChange={(e) => setTarget(e.target.value)}
          >
            <option value="">Chọn thành viên</option>
            {candidates.map((m) => (
              <option key={m.studentUserId} value={m.studentUserId}>
                {m.fullName} · {m.studentCode}
              </option>
            ))}
          </SelectField>
        </div>
        <Button
          variant="ocean"
          disabled={!member}
          onClick={() => member && request({ kind: "transfer", group, member })}
        >
          Chuyển quyền trưởng nhóm
        </Button>
      </div>
    </div>
  );
}

function describe(change: Change) {
  switch (change.kind) {
    case "respond": {
      const accept = change.decision === "ACCEPTED";
      const i = change.invitation;
      return {
        title: accept ? "Chấp nhận lời mời?" : "Từ chối lời mời?",
        description:
          i.groupName +
          " · " +
          i.classCode +
          " · " +
          i.assignmentTitle +
          (accept ? ". Các lời mời khác cho bài tập này sẽ bị từ chối." : ""),
        success: accept
          ? "Đã tham gia nhóm " + i.groupName + "."
          : "Đã từ chối lời mời của nhóm " + i.groupName + ".",
      };
    }
    case "transfer":
      return {
        title: "Chuyển quyền trưởng nhóm?",
        description:
          change.group.name +
          " · " +
          change.member.fullName +
          " (" +
          change.member.studentCode +
          ") sẽ trở thành trưởng nhóm. Bạn sẽ là thành viên.",
        success:
          "Đã chuyển quyền trưởng nhóm cho " + change.member.fullName + ".",
      };
    case "leave":
      return {
        title: "Rời nhóm?",
        description:
          change.group.name +
          " · " +
          change.group.assignmentTitle +
          ". Bạn sẽ mất quyền truy cập nhóm.",
        success: "Đã rời nhóm " + change.group.name + ".",
      };
    case "disband":
      return {
        title: "Giải tán nhóm?",
        description:
          change.group.name +
          " · " +
          change.group.assignmentTitle +
          ". Mọi lời mời đang chờ sẽ hết hiệu lực. Không thể hoàn tác.",
        success: "Đã giải tán nhóm " + change.group.name + ".",
      };
  }
}

function allowed(change: Change, id: number, groups: Group[]) {
  if (change.kind === "respond") {
    const i = change.invitation;
    if (
      (i.status && i.status !== "INVITATION_PENDING") ||
      i.invitedStudentId !== id ||
      !(Date.parse(i.expiresAt) > Date.now())
    )
      return false;
    return (
      change.decision === "DECLINED" ||
      !groups.some(
        (g) => g.status === "ACTIVE" && g.assignmentId === i.assignmentId
      )
    );
  }
  const g = change.group;
  if (!canChange(g, id)) return false;
  if (change.kind === "leave") return g.leaderUserId !== id;
  if (g.leaderUserId !== id) return false;
  if (change.kind === "disband")
    return g.memberCount === 1 && g.members.length === 1;
  return (
    change.member.studentUserId !== id &&
    g.members.some((m) => m.studentUserId === change.member.studentUserId)
  );
}

export function ConfirmChange({
  change,
  groups,
  close,
  refresh,
  transferred,
}: {
  change: Change;
  groups: Group[];
  close: () => void;
  refresh: (result: Feedback) => void;
  transferred: (group: Group, text: string) => void;
}) {
  const { user, hasPermission } = useAuth();
  const [busy, setBusy] = useState(false);
  const { title, description, success } = describe(change);
  async function submit() {
    if (busy || user?.role !== "STUDENT" || !hasPermission("GROUP_MANAGE"))
      return;
    if (!allowed(change, user.id, groups)) {
      refresh({
        text: "Thao tác không còn hợp lệ hoặc lời mời đã hết hạn.",
        error: true,
      });
      return;
    }
    setBusy(true);
    try {
      if (change.kind === "respond") {
        await apiClient.patch<Invitation>(
          "/groups/invitations/" + change.invitation.id + "/respond",
          { decision: change.decision }
        );
      } else {
        const path = "/groups/" + change.group.id;
        if (change.kind === "transfer") {
          const updated = await apiClient.patch<Group>(path + "/leader", {
            newLeaderStudentId: change.member.studentUserId,
          });
          transferred(updated, success);
          return;
        }
        if (change.kind === "leave")
          await apiClient.delete<void>(path + "/members/me");
        else await apiClient.delete<Group>(path);
      }
      refresh({ text: success });
    } catch (e) {
      // A competing update or a lost response can invalidate the current permissions.
      refresh({ text: message(e), error: true });
    }
  }
  return (
    <ConfirmDialog
      open
      title={title}
      description={description}
      variant={
        change.kind === "transfer" ||
        (change.kind === "respond" && change.decision === "ACCEPTED")
          ? "primary"
          : "danger"
      }
      loading={busy}
      onCancel={close}
      onConfirm={submit}
    />
  );
}
