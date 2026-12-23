import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";
import { blocked, dateLabel, type Group } from "./model";

export function GroupCard({
  group,
  userId,
  open,
  invite,
}: {
  group: Group;
  userId: number;
  open: () => void;
  invite: () => void;
}) {
  const leader = group.leaderUserId === userId;
  return (
    <Card className="flex min-w-0 flex-col gap-3 p-5 text-sm wrap-anywhere">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <strong className="text-ocean">{group.classCode}</strong>
        {group.status === "ACTIVE" ? (
          <StatusBadge status="ACTIVE" />
        ) : (
          <span>Đã giải tán</span>
        )}
      </div>
      <div>
        <h2 className="text-lg font-bold text-ocean-dark">{group.name}</h2>
        <p>{group.assignmentTitle}</p>
      </div>
      <p>Trưởng nhóm · {leader ? "Bạn" : group.leaderName}</p>
      <p>
        {group.memberCount}/{group.maxGroupSize} thành viên · Tối thiểu{" "}
        {group.minGroupSize}
      </p>
      {group.groupLocked && <p>Đã khóa danh sách nhóm</p>}
      <div className="mt-auto flex flex-wrap gap-2 border-t border-border pt-3">
        <Button size="sm" variant="secondary" onClick={open}>
          Xem nhóm
        </Button>
        {!blocked(group, userId) && (
          <Button size="sm" onClick={invite}>
            Mời thành viên
          </Button>
        )}
      </div>
    </Card>
  );
}

export function Detail({
  group,
  userId,
  invite,
  now,
}: {
  group: Group;
  userId: number;
  invite: () => void;
  now: number;
}) {
  const pending = group.pendingInvitations.filter(
    (i) => Date.parse(i.expiresAt) > now
  );
  const reason = blocked(group, userId);
  return (
    <div className="space-y-4 text-sm wrap-anywhere">
      <Card className="space-y-3 p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-xl font-bold text-ocean">{group.name}</h2>
          {group.status === "ACTIVE" ? (
            <StatusBadge status="ACTIVE" />
          ) : (
            <span>Đã giải tán</span>
          )}
        </div>
        <p>
          {group.classCode} · {group.assignmentTitle}
        </p>
        <p>Trưởng nhóm · {group.leaderName}</p>
        <p>
          Quy mô nhóm · {group.minGroupSize}–{group.maxGroupSize} thành viên
        </p>
        {reason ? (
          <p className="font-medium text-ocean">{reason}</p>
        ) : (
          <Button onClick={invite}>Mời thành viên</Button>
        )}
      </Card>
      <Card className="space-y-3 p-5">
        <h3 className="font-semibold">
          Thành viên ({group.memberCount}/{group.maxGroupSize})
        </h3>
        <ul className="divide-y divide-border">
          {group.members.map((m) => (
            <li
              key={m.studentUserId}
              className="flex flex-wrap items-center justify-between gap-2 py-3"
            >
              <div>
                <strong>
                  {m.fullName}
                  {m.studentUserId === userId && " (Bạn)"}
                </strong>
                <p className="text-muted">
                  {m.studentCode} · {m.email}
                </p>
              </div>
              <span
                className={
                  m.leader
                    ? "rounded-full bg-primary-soft px-3 py-1 font-semibold text-primary-soft-foreground"
                    : "text-muted"
                }
              >
                {m.leader ? "Trưởng nhóm" : "Thành viên"}
              </span>
            </li>
          ))}
        </ul>
      </Card>
      <Card className="space-y-3 p-5">
        <h3 className="font-semibold">Lời mời đang chờ ({pending.length})</h3>
        {!pending.length && <p>Không có lời mời đang chờ.</p>}
        {pending.map((i) => (
          <div key={i.id} className="rounded-xl bg-surface-muted p-3">
            <strong>
              {i.invitedStudentName} · {i.invitedStudentCode}
            </strong>
            <p>Hết hạn · {dateLabel(i.expiresAt)}</p>
          </div>
        ))}
      </Card>
    </div>
  );
}
