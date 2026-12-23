"use client";
import { useEffect, useState, type ReactNode } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuth } from "@/contexts/auth-context";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { SelectField } from "@/components/ui/form-field";
import { PageHeader } from "@/components/ui/page-header";
import { ProgressBar } from "@/components/ui/progress-bar";
import { StatusBadge } from "@/components/ui/status-badge";
import { Editor, type Attempt } from "./editor";
import { History } from "./history";
import {
  blocked,
  member,
  message,
  milestonesPath,
  dateLabel,
  type Group,
  type Milestone,
} from "./model";

function Load<T>({
  path,
  children,
  retry,
}: {
  path: string;
  children: (data: T) => ReactNode;
  retry: () => void;
}) {
  const [result, setResult] = useState<{ data: T } | { error: string }>();
  useEffect(() => {
    let current = true;
    apiClient.get<T>(path).then(
      (data) => {
        if (current) setResult({ data });
      },
      (err) => {
        if (current) setResult({ error: message(err) });
      }
    );
    return () => {
      current = false;
    };
  }, [path]);
  if (!result)
    return (
      <div
        role="status"
        aria-label="Đang tải"
        className="h-36 animate-pulse rounded-2xl bg-ocean-soft"
      />
    );
  if ("error" in result)
    return (
      <div
        role="alert"
        className="space-y-3 rounded-xl bg-surface p-5 text-red-700"
      >
        <p>Không tải được dữ liệu. {result.error}</p>
        <Button variant="outline" onClick={retry}>
          Thử lại
        </Button>
      </div>
    );
  return children(result.data);
}

export default function SubmissionsPage() {
  const { user, hasPermission } = useAuth();
  if (
    !user ||
    user.role !== "STUDENT" ||
    !hasPermission("GROUP_MANAGE") ||
    ![
      "SUBMISSION_MANAGE",
      "ASSIGNMENT_MANAGE",
      "EVALUATION_VIEW",
      "REQUIREMENT_MANAGE",
    ].some((code) => hasPermission(code))
  )
    return <EmptyState title="Bạn không có quyền xem bài nộp của nhóm." />;
  return (
    <Workspace
      key={user.id}
      userId={user.id}
      write={hasPermission("SUBMISSION_MANAGE")}
    />
  );
}
function readAttempts(key: string): Record<string, Attempt | undefined> {
  try {
    const parsed = JSON.parse(sessionStorage.getItem(key) ?? "{}");
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch {
    return {};
  }
}
function Workspace({ userId, write }: { userId: number; write: boolean }) {
  const [selected, setSelected] = useState("");
  const [revision, setRevision] = useState(0);
  const [notice, setNotice] = useState("");
  const storageKey = "portal:pending-submissions:" + userId;
  const [attempts, setAttempts] = useState(() => readAttempts(storageKey));
  function remember(key: string, value?: Attempt) {
    setAttempts((prev) => ({ ...prev, [key]: value }));
    try {
      const stored = readAttempts(storageKey);
      if (value) stored[key] = value;
      else delete stored[key];
      if (Object.keys(stored).length)
        sessionStorage.setItem(storageKey, JSON.stringify(stored));
      else sessionStorage.removeItem(storageKey);
    } catch {
      // When browser storage is unavailable, retries still work on this page.
    }
  }
  const reload = () => setRevision((n) => n + 1);
  const refresh = (
    <Button variant="outline" size="sm" onClick={reload}>
      Làm mới
    </Button>
  );
  return (
    <div className="space-y-5">
      <PageHeader title="Tiến độ và nộp sản phẩm" actions={refresh} />
      {notice && (
        <p className="rounded-xl bg-primary-soft p-4 text-sm" role="status">
          {notice}
        </p>
      )}
      <Load<Group[]> key={revision} path="/groups/my" retry={reload}>
        {(list) => {
          const groups = list.filter((g) => member(g, userId));
          if (!groups.length)
            return (
              <EmptyState
                title="Bạn chưa tham gia nhóm đang hoạt động"
                action={refresh}
              />
            );
          const group = groups.find((g) => String(g.id) === selected);
          return (
            <>
              <Card className="p-5">
                <SelectField
                  id="group"
                  label="Lớp học phần · Bài tập · Nhóm"
                  value={group ? selected : ""}
                  onChange={(e) => {
                    setSelected(e.target.value);
                    setNotice("");
                  }}
                >
                  <option value="">Chọn nhóm thực hiện</option>
                  {groups.map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.classCode} · {g.assignmentTitle} · {g.name}
                    </option>
                  ))}
                </SelectField>
              </Card>
              {group && (
                <Load<Milestone[]>
                  key={group.id}
                  path={milestonesPath(group.id)}
                  retry={reload}
                >
                  {(rows) =>
                    rows.length ? (
                      <div className="space-y-4">
                        {rows.map((m) => {
                          const key = group.id + ":" + m.milestoneId;
                          return (
                            <MilestoneCard
                              key={key}
                              group={group}
                              m={m}
                              write={write}
                              leader={userId === group.leaderUserId}
                              attempt={attempts[key]}
                              remember={(value) => remember(key, value)}
                              complete={(text) => {
                                setNotice(text);
                                reload();
                              }}
                            />
                          );
                        })}
                      </div>
                    ) : (
                      <EmptyState
                        title="Bài tập chưa có mốc thực hiện"
                        action={refresh}
                      />
                    )
                  }
                </Load>
              )}
            </>
          );
        }}
      </Load>
    </div>
  );
}
function MilestoneCard({
  group,
  m,
  leader,
  write,
  attempt,
  remember,
  complete,
}: {
  group: Group;
  m: Milestone;
  leader: boolean;
  write: boolean;
  attempt?: Attempt;
  remember: (value?: Attempt) => void;
  complete: (text: string) => void;
}) {
  const [mode, setMode] = useState<"submit" | "progress">();
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const remaining = Date.parse(m.dueAt) - now + 1;
    if (remaining > 0) {
      const timer = setTimeout(
        () => setNow(Date.now()),
        Math.min(remaining, 2147483647)
      );
      return () => clearTimeout(timer);
    }
  }, [now, m.dueAt]);
  const reason = blocked(m, now);
  const pending =
    attempt &&
    !m.submissions.some(
      (s) =>
        s.idempotencyKey === attempt.idempotencyKey &&
        s.fileId === attempt.fileId
    )
      ? attempt
      : undefined;
  const canSubmit = write && leader && !reason;
  return (
    <Card className="space-y-4 p-5 text-sm wrap-anywhere">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-bold text-ocean-dark">
          {m.orderIndex}. {m.title}
        </h2>
        <StatusBadge status={m.progressStatus} />
      </div>
      {m.deliverableDescription && (
        <p className="whitespace-pre-wrap">{m.deliverableDescription}</p>
      )}
      <div className="flex flex-wrap justify-between gap-2 rounded-xl bg-surface-muted p-4">
        <span>Hạn nộp · {dateLabel(m.dueAt)}</span>
        <strong>
          Đã nộp {m.submissionCount}/{m.maxSubmissions} · Còn{" "}
          {m.remainingSubmissions} lượt
        </strong>
      </div>
      <ProgressBar value={m.progressPercent} />
      {m.progressNote && (
        <p className="whitespace-pre-wrap">Ghi chú · {m.progressNote}</p>
      )}
      <div className="flex flex-wrap items-center gap-3">
        {write && (
          <Button variant="outline" onClick={() => setMode("progress")}>
            Cập nhật tiến độ
          </Button>
        )}
        {canSubmit ? (
          <Button onClick={() => setMode("submit")}>
            {pending
              ? "Thử lại bước nộp"
              : m.submissionCount
                ? "Nộp phiên bản mới"
                : "Nộp sản phẩm"}
          </Button>
        ) : (
          <span className="text-muted">
            {reason ||
              (!write
                ? "Bạn chỉ có quyền xem."
                : "Chỉ trưởng nhóm được nộp sản phẩm.")}
          </span>
        )}
      </div>
      <History items={m.submissions} />
      {mode && write && (mode === "progress" || leader) && (
        <Editor
          group={group}
          m={m}
          mode={mode}
          attempt={pending}
          remember={remember}
          complete={complete}
          close={() => setMode(undefined)}
        />
      )}
    </Card>
  );
}
