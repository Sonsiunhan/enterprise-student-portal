"use client";
import { useEffect, useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { SelectField } from "@/components/ui/form-field";
import { EmptyState } from "@/components/ui/empty-state";
import { errorText, loadResults, type Group, type Result } from "./model";
import { Results } from "./results";

function Loading() {
  return (
    <div
      role="status"
      aria-label="Đang tải"
      className="grid gap-4 md:grid-cols-2"
    >
      {[1, 2].map((n) => (
        <div key={n} className="h-40 animate-pulse rounded-2xl bg-ocean-soft" />
      ))}
    </div>
  );
}
function Failure({ error, retry }: { error: string; retry: () => void }) {
  return (
    <div role="alert">
      <EmptyState
        title={error}
        action={<Button onClick={retry}>Thử lại</Button>}
      />
    </div>
  );
}

export default function ResultsPage() {
  const { user, hasPermission } = useAuth();
  if (
    user?.role !== "STUDENT" ||
    !hasPermission("EVALUATION_VIEW") ||
    !hasPermission("GROUP_MANAGE")
  )
    return <EmptyState title="Bạn không có quyền xem kết quả nhóm." />;
  return <GroupResults key={user.id} userId={user.id} />;
}

function GroupResults({ userId }: { userId: number }) {
  const [selected, setSelected] = useState("");
  const [revision, setRevision] = useState(0);
  function refresh() {
    setRevision((n) => n + 1);
  }
  return (
    <div className="space-y-5">
      <PageHeader
        title="Kết quả đánh giá"
        actions={<Button onClick={refresh}>Làm mới</Button>}
      />
      <Groups
        key={revision}
        userId={userId}
        selected={selected}
        select={setSelected}
        retry={refresh}
      />
    </div>
  );
}

function Groups({
  userId,
  selected,
  select,
  retry,
}: {
  userId: number;
  selected: string;
  select: (id: string) => void;
  retry: () => void;
}) {
  const [groups, setGroups] = useState<Group[]>();
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    apiClient
      .get<Group[]>("/groups/my")
      .then((data) => {
        if (active)
          setGroups(
            (data ?? []).filter(
              (g) =>
                g.status === "ACTIVE" &&
                g.members?.some((m) => m.studentUserId === userId)
            )
          );
      })
      .catch((e) => {
        if (active) setError(errorText(e));
      });
    return () => {
      active = false;
    };
  }, [userId]);
  if (error) return <Failure error={error} retry={retry} />;
  if (!groups) return <Loading />;
  if (!groups.length) return <EmptyState title="Bạn chưa tham gia nhóm nào" />;
  const group = groups.find((g) => String(g.id) === selected) ?? groups[0];
  return (
    <>
      <Card className="min-w-0 space-y-4 p-5">
        <SelectField
          id="group"
          label="Lớp học phần · Bài tập · Nhóm"
          value={group.id}
          onChange={(e) => select(e.target.value)}
        >
          {groups.map((g) => (
            <option key={g.id} value={g.id}>
              {g.classCode} · {g.assignmentTitle} · {g.name}
            </option>
          ))}
        </SelectField>
        <div className="flex flex-wrap items-center gap-3 wrap-anywhere">
          <span className="rounded-full bg-primary-soft px-3 py-1 text-sm font-semibold text-primary-soft-foreground">
            {group.classCode}
          </span>
          <h2 className="font-semibold text-ocean-dark">
            {group.assignmentTitle}
          </h2>
          <span className="text-sm text-muted">{group.name}</span>
        </div>
      </Card>
      <Evaluations key={group.id} groupId={group.id} retry={retry} />
    </>
  );
}
function Evaluations({
  groupId,
  retry,
}: {
  groupId: number;
  retry: () => void;
}) {
  const [rows, setRows] = useState<Result[]>();
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    loadResults(groupId).then(
      (data) => {
        if (active) setRows(data);
      },
      (e) => {
        if (active) setError(errorText(e));
      }
    );
    return () => {
      active = false;
    };
  }, [groupId]);
  if (error) return <Failure error={error} retry={retry} />;
  if (!rows) return <Loading />;
  return <Results rows={rows} groupId={groupId} />;
}
