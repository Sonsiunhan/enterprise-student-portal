"use client";
import { useEffect, useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { StatusBadge } from "@/components/ui/status-badge";
import { TaskCard } from "../assignments/tasks";
import { GroupCard, Detail } from "./detail";
import { Resource } from "./resource";
import { CreateGroup, Invite } from "./forms";
import {
  blocked,
  dateLabel,
  message,
  type Group,
  type Invitation,
} from "./model";

type Section = "groups" | "assignments";
type Action =
  { kind: "create"; assignmentId?: number } | { kind: "invite"; group: Group };
const grid = "grid gap-4 sm:grid-cols-2 lg:grid-cols-3";

export function StudentWorkspace({ section }: { section: Section }) {
  const { user, hasPermission } = useAuth();
  const [revision, setRevision] = useState(0);
  if (!user || user.role !== "STUDENT" || !hasPermission("GROUP_MANAGE"))
    return <EmptyState title="Bạn không có quyền quản lý nhóm sinh viên." />;
  return (
    <Resource<Group[]> key={user.id + "-" + revision} path="/groups/my">
      {(groups) => (
        <Board
          section={section}
          initial={groups}
          userId={user.id}
          reload={() => setRevision((n) => n + 1)}
        />
      )}
    </Resource>
  );
}
function Board({
  section,
  initial,
  userId,
  reload,
}: {
  section: Section;
  initial: Group[];
  userId: number;
  reload: () => void;
}) {
  const [groups, setGroups] = useState(initial);
  const [received, setReceived] = useState<Invitation[]>();
  const [failure, setFailure] = useState("");
  const [action, setAction] = useState<Action>();
  const [detail, setDetail] = useState<Group>();
  const [opening, setOpening] = useState<number>();
  const [notice, setNotice] = useState("");
  const [openError, setOpenError] = useState<{
    group: Group;
    reason: string;
  }>();
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    let active = true;
    apiClient.get<Invitation[]>("/groups/invitations/me").then(
      (list) => {
        if (active) setReceived(list);
      },
      (e) => {
        if (active) setFailure(message(e));
      }
    );
    const timer = setInterval(() => setNow(Date.now()), 30000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);
  const tasks = section === "assignments";
  const pending = received?.filter((i) => Date.parse(i.expiresAt) > now) ?? [];
  const available = pending.filter(
    (i) =>
      !groups.some(
        (g) => g.assignmentId === i.assignmentId && g.status === "ACTIVE"
      )
  );
  const options = Array.from(
    new Map(available.map((i) => [i.assignmentId, i])).values()
  );
  function update(group: Group, msg: string) {
    setGroups((list) => [group, ...list.filter((g) => g.id !== group.id)]);
    setAction(undefined);
    setOpenError(undefined);
    setDetail(group);
    setNotice(msg);
  }
  async function open(group: Group) {
    if (opening) return;
    setOpening(group.id);
    setNotice("");
    setOpenError(undefined);
    try {
      update(await apiClient.get<Group>("/groups/" + group.id), "");
    } catch (e) {
      setOpenError({ group, reason: message(e) });
    } finally {
      setOpening(undefined);
    }
  }
  function invite(group: Group) {
    if (!opening && !blocked(group, userId))
      setAction({ kind: "invite", group });
  }
  const create = (
    <Button disabled={!!opening} onClick={() => setAction({ kind: "create" })}>
      + Tạo nhóm mới
    </Button>
  );
  return (
    <div className="space-y-5">
      <PageHeader
        stats={
          !tasks && !detail
            ? [{ label: "ID tài khoản của bạn", value: String(userId) }]
            : undefined
        }
        title={
          detail ? "Chi tiết nhóm" : tasks ? "Bài tập lớp" : "Nhóm của tôi"
        }
        actions={
          detail ? (
            <Button
              onClick={() => {
                setDetail(undefined);
                setNotice("");
              }}
            >
              ← Quay lại
            </Button>
          ) : (
            create
          )
        }
      />
      {notice && (
        <p
          role="status"
          className="rounded-xl bg-surface p-4 text-sm wrap-anywhere"
        >
          {notice}
        </p>
      )}
      {detail ? (
        <Detail
          group={detail}
          userId={userId}
          now={now}
          invite={() => invite(detail)}
        />
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-semibold text-ocean">
              {tasks ? "Bài tập đã có nhóm" : "Nhóm đang tham gia"} (
              {groups.length})
            </h2>
            <Button
              variant="outline"
              size="sm"
              disabled={!!opening}
              onClick={reload}
            >
              Làm mới
            </Button>
          </div>
          {openError && (
            <div role="alert" className="text-red-700">
              {openError.reason}{" "}
              <Button onClick={() => open(openError.group)} variant="outline">
                Thử lại
              </Button>
            </div>
          )}
          {opening && (
            <div
              role="status"
              className="animate-pulse rounded-lg bg-ocean-soft p-3"
            >
              Đang tải chi tiết nhóm…
            </div>
          )}
          {groups.length ? (
            <div className={grid}>
              {groups.map((g) =>
                tasks ? (
                  <TaskCard key={g.id} group={g} view={() => open(g)} />
                ) : (
                  <GroupCard
                    key={g.id}
                    group={g}
                    userId={userId}
                    open={() => open(g)}
                    invite={() => invite(g)}
                  />
                )
              )}
            </div>
          ) : (
            <EmptyState
              title={
                tasks
                  ? "Chưa có bài tập đã lập nhóm"
                  : "Bạn chưa tham gia nhóm nào"
              }
            />
          )}
          {failure ? (
            <div
              role="alert"
              className="rounded-xl bg-surface p-4 text-red-700"
            >
              Không tải được lời mời. {failure}{" "}
              <Button variant="outline" onClick={reload}>
                Thử lại
              </Button>
            </div>
          ) : !received ? (
            <div
              role="status"
              aria-label="Đang tải lời mời"
              className="h-24 animate-pulse rounded-xl bg-ocean-soft"
            />
          ) : (
            <>
              <h2 className="font-semibold text-ocean">
                {tasks ? "Bài tập có lời mời, chưa có nhóm" : "Lời mời đã nhận"}
              </h2>
              {tasks ? (
                options.length ? (
                  <div className={grid}>
                    {options.map((i) => (
                      <Card
                        key={i.assignmentId}
                        className="space-y-3 p-5 text-sm wrap-anywhere"
                      >
                        <strong className="text-ocean">{i.classCode}</strong>
                        <h3 className="text-lg font-semibold">
                          {i.assignmentTitle}
                        </h3>
                        <p>
                          Chưa có nhóm ·{" "}
                          {
                            available.filter(
                              (a) => a.assignmentId === i.assignmentId
                            ).length
                          }{" "}
                          lời mời
                        </p>
                        <Button
                          disabled={!!opening}
                          onClick={() =>
                            setAction({
                              kind: "create",
                              assignmentId: i.assignmentId,
                            })
                          }
                        >
                          Tạo nhóm
                        </Button>
                      </Card>
                    ))}
                  </div>
                ) : (
                  <EmptyState title="Chưa có bài tập khác từ lời mời" />
                )
              ) : pending.length ? (
                <div className={grid}>
                  {pending.map((i) => (
                    <Card
                      key={i.id}
                      className="space-y-2 p-5 text-sm wrap-anywhere"
                    >
                      <StatusBadge status="INVITATION_PENDING" />
                      <h3 className="text-lg font-semibold">{i.groupName}</h3>
                      <p>
                        {i.classCode} · {i.assignmentTitle}
                      </p>
                      <p>Người mời · {i.invitedByName}</p>
                      <p>Hết hạn · {dateLabel(i.expiresAt)}</p>
                    </Card>
                  ))}
                </div>
              ) : (
                <EmptyState title="Không có lời mời đang chờ" />
              )}
            </>
          )}
        </>
      )}
      {action?.kind === "create" && (
        <CreateGroup
          groups={groups}
          options={options}
          initial={action.assignmentId}
          update={update}
          close={() => setAction(undefined)}
        />
      )}
      {action?.kind === "invite" && (
        <Invite
          group={action.group}
          update={update}
          close={() => setAction(undefined)}
        />
      )}
    </div>
  );
}
