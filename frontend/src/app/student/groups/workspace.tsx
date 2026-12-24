"use client";
import { useEffect, useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { useToast } from "@/contexts/toast-context";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { StatusBadge } from "@/components/ui/status-badge";
import { TaskCard } from "../assignments/tasks";
import { GroupCard, Detail } from "./detail";
import {
  Membership,
  ConfirmChange,
  type Change,
  type Feedback,
} from "./membership";
import { Resource } from "./resource";
import { CreateGroup, Invite } from "./forms";
import {
  blocked,
  dateLabel,
  message,
  type AssignmentRef,
  type Group,
  type Invitation,
} from "./model";

type EnrolledAssignment = {
  id: number;
  classCode: string;
  courseName: string;
  semester: string;
  title: string;
  enterpriseName: string | null;
  requirementTitle: string;
  minGroupSize: number;
  maxGroupSize: number;
  groupLocked: boolean;
  status: string;
  milestones: { id: number; title: string; dueAt: string }[];
};

function readHighlightId(): number | null {
  if (typeof window === "undefined") return null;
  const raw = new URLSearchParams(window.location.search).get("highlight");
  const parsed = raw ? Number(raw) : NaN;
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
}

type Section = "groups" | "assignments";
type Action =
  { kind: "create"; assignmentId?: number } | { kind: "invite"; group: Group };
const grid = "grid gap-4 sm:grid-cols-2 lg:grid-cols-3";

export function StudentWorkspace({ section }: { section: Section }) {
  const { user, hasPermission } = useAuth();
  const toast = useToast();
  const [revision, setRevision] = useState(0);
  const [feedback, setFeedback] = useState<Feedback>();
  function refresh(result?: Feedback) {
    if (result && !result.error) {
      toast.success(result.text);
      setFeedback(undefined);
    } else {
      setFeedback(result);
    }
    setRevision((n) => n + 1);
  }
  if (!user || user.role !== "STUDENT" || !hasPermission("GROUP_MANAGE"))
    return <EmptyState title="Bạn không có quyền quản lý nhóm sinh viên." />;
  return (
    <>
      {feedback && feedback.error && (
        <p
          role="alert"
          className="mb-4 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700"
        >
          {feedback.text}
        </p>
      )}
      <Resource<Group[]> key={user.id + "-" + revision} path="/groups/my">
        {(groups) => (
          <Board
            section={section}
            initial={groups}
            userId={user.id}
            reload={refresh}
            clearFeedback={() => setFeedback(undefined)}
          />
        )}
      </Resource>
    </>
  );
}
function Board({
  section,
  initial,
  userId,
  reload,
  clearFeedback,
}: {
  section: Section;
  initial: Group[];
  userId: number;
  reload: (feedback?: Feedback) => void;
  clearFeedback: () => void;
}) {
  const toast = useToast();
  const [groups, setGroups] = useState(initial);
  const [enrolled, setEnrolled] = useState<EnrolledAssignment[]>([]);
  const [received, setReceived] = useState<Invitation[]>();
  const [failure, setFailure] = useState("");
  const [change, setChange] = useState<Change>();
  const [action, setAction] = useState<Action>();
  const [detail, setDetail] = useState<Group>();
  const [opening, setOpening] = useState<number>();
  const [openError, setOpenError] = useState<{
    group: Group;
    reason: string;
  }>();
  const [now, setNow] = useState(() => Date.now());
  const highlightId = readHighlightId();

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
    apiClient
      .get<EnrolledAssignment[]>("/student/assignments")
      .then((list) => {
        if (active && Array.isArray(list)) setEnrolled(list);
      })
      .catch(() => {});

    return () => {
      active = false;
    };
  }, []);
  const tasks = section === "assignments";
  const pending =
    received?.filter(
      (i) =>
        i.invitedStudentId === userId &&
        (!i.status || i.status === "INVITATION_PENDING") &&
        Date.parse(i.expiresAt) > now
    ) ?? [];
  useEffect(() => {
    const earliest = Math.min(
      ...(received ?? [])
        .concat(detail?.pendingInvitations ?? [])
        .map((i) => Date.parse(i.expiresAt))
        .filter((time) => time > now)
    );
    if (!Number.isFinite(earliest)) return;
    const timer = setTimeout(
      () => setNow(Date.now()),
      Math.min(2147483647, Math.max(0, earliest - Date.now()))
    );
    return () => clearTimeout(timer);
  }, [received, detail, now]);
  const ungroupedEnrolled = enrolled.filter(
    (a) => !groups.some((g) => g.assignmentId === a.id && g.status === "ACTIVE")
  );
  const available = pending.filter(
    (i) =>
      !groups.some(
        (g) => g.assignmentId === i.assignmentId && g.status === "ACTIVE"
      )
  );
  const optionMap = new Map<number, AssignmentRef>();
  for (const a of ungroupedEnrolled) {
    optionMap.set(a.id, {
      assignmentId: a.id,
      assignmentTitle: a.title,
      classCode: a.classCode,
    });
  }
  for (const i of available) {
    if (!optionMap.has(i.assignmentId)) {
      optionMap.set(i.assignmentId, {
        assignmentId: i.assignmentId,
        assignmentTitle: i.assignmentTitle,
        classCode: i.classCode,
      });
    }
  }
  const options = Array.from(optionMap.values());
  function update(group: Group, msg: string) {
    clearFeedback();
    setChange(undefined);
    setGroups((list) => [group, ...list.filter((g) => g.id !== group.id)]);
    setAction(undefined);
    setOpenError(undefined);
    setDetail(group);
    if (msg) toast.success(msg);
  }
  async function open(group: Group) {
    if (opening) return;
    setOpening(group.id);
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
  const content = (
    <div inert={!!change} className="space-y-5">
      <PageHeader
        stats={
          !tasks && !detail
            ? [{ label: "ID tài khoản của bạn", value: String(userId) }]
            : tasks && !detail
              ? [
                  {
                    label: "Bài tập lớp",
                    value: String(groups.length + ungroupedEnrolled.length),
                  },
                  { label: "Đã có nhóm", value: String(groups.length) },
                ]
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
              }}
            >
              ← Quay lại
            </Button>
          ) : (
            create
          )
        }
      />
      {detail ? (
        <>
          <Detail
            group={detail}
            userId={userId}
            now={now}
            invite={() => invite(detail)}
          />
          <Membership
            key={detail.id}
            group={detail}
            userId={userId}
            request={setChange}
          />
        </>
      ) : (
        <>
          {tasks && ungroupedEnrolled.length > 0 && (
            <div className="space-y-3">
              <h2 className="font-semibold text-ocean">
                Bài tập lớp mới được giao · Chưa có nhóm (
                {ungroupedEnrolled.length})
              </h2>
              <div className={grid}>
                {ungroupedEnrolled.map((asg) => {
                  const isHighlighted = highlightId === asg.id;
                  return (
                    <Card
                      key={asg.id}
                      className={`flex min-w-0 flex-col gap-3 p-5 text-sm wrap-anywhere transition-all duration-200 ${
                        isHighlighted
                          ? "border-ocean ring-2 ring-primary/50"
                          : ""
                      }`}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <strong className="text-ocean">{asg.classCode}</strong>
                        <span className="rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-800">
                          Chưa có nhóm
                        </span>
                      </div>
                      <div>
                        <h3 className="text-lg font-bold text-ocean-dark">
                          {asg.title}
                        </h3>
                        <p className="text-muted">
                          {asg.courseName} · {asg.semester}
                        </p>
                      </div>
                      {asg.enterpriseName && (
                        <p className="text-muted">
                          Doanh nghiệp: <strong>{asg.enterpriseName}</strong>
                        </p>
                      )}
                      <p>
                        {asg.milestones.length} mốc · Quy mô {asg.minGroupSize}–
                        {asg.maxGroupSize} thành viên
                      </p>
                      <Button
                        className="mt-auto"
                        disabled={!!opening || asg.groupLocked}
                        onClick={() =>
                          setAction({ kind: "create", assignmentId: asg.id })
                        }
                      >
                        {asg.groupLocked
                          ? "Đã khóa lập nhóm"
                          : "Tạo nhóm cho bài tập này"}
                      </Button>
                    </Card>
                  );
                })}
              </div>
            </div>
          )}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-semibold text-ocean">
              {tasks ? "Bài tập đã có nhóm" : "Nhóm đang tham gia"} (
              {groups.length})
            </h2>
            <Button
              variant="outline"
              size="sm"
              disabled={!!opening}
              onClick={() => reload()}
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
              <Button variant="outline" onClick={() => reload()}>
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
                      <div className="flex flex-wrap gap-2 pt-2">
                        {available.includes(i) ? (
                          <Button
                            size="sm"
                            disabled={!!opening}
                            onClick={() =>
                              setChange({
                                kind: "respond",
                                invitation: i,
                                decision: "ACCEPTED",
                              })
                            }
                          >
                            Chấp nhận
                          </Button>
                        ) : (
                          <p>Bạn đã có nhóm trong bài tập này.</p>
                        )}
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={!!opening}
                          onClick={() =>
                            setChange({
                              kind: "respond",
                              invitation: i,
                              decision: "DECLINED",
                            })
                          }
                        >
                          Từ chối
                        </Button>
                      </div>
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
  return (
    <>
      {content}
      {change && (
        <ConfirmChange
          change={change}
          groups={groups}
          close={() => setChange(undefined)}
          refresh={reload}
          transferred={update}
        />
      )}
    </>
  );
}
