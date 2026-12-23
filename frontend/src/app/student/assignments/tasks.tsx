import { useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";
import { Resource } from "../groups/resource";
import { dateLabel, type Group, type Milestone } from "../groups/model";

export function TaskCard({ group, view }: { group: Group; view: () => void }) {
  const { hasPermission } = useAuth();
  const [expanded, setExpanded] = useState(false);
  const canRead = [
    "SUBMISSION_MANAGE",
    "EVALUATION_VIEW",
    "ASSIGNMENT_MANAGE",
    "REQUIREMENT_MANAGE",
  ].some((p) => hasPermission(p));
  return (
    <Card className="flex min-w-0 flex-col gap-3 p-5 text-sm wrap-anywhere">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <strong className="text-ocean">{group.classCode}</strong>
        <span className="rounded-full bg-primary-soft px-3 py-1 text-xs font-semibold text-primary-soft-foreground">
          Đã có nhóm
        </span>
      </div>
      <h2 className="text-lg font-bold text-ocean-dark">
        {group.assignmentTitle}
      </h2>
      <p>
        {group.name} · {group.memberCount} thành viên
      </p>
      <p>
        Quy mô nhóm · {group.minGroupSize}–{group.maxGroupSize} thành viên
      </p>
      {group.groupLocked && <p>Đã khóa danh sách nhóm</p>}
      {canRead && (
        <Resource<Milestone[]> path={"/groups/" + group.id + "/milestones"}>
          {(rows) => {
            const next =
              rows.find(
                (row) =>
                  row.progressStatus !== "SUBMITTED" &&
                  row.progressStatus !== "OVERDUE"
              ) ?? rows.at(-1);
            if (!next) return <p>Chưa có mốc thực hiện.</p>;
            return (
              <div className="space-y-3 rounded-xl bg-surface-muted p-3">
                {(expanded ? rows : [next]).map((row) => (
                  <div key={row.milestoneId} className="space-y-1">
                    <strong>{row.title}</strong>
                    <p>Hạn nộp · {dateLabel(row.dueAt)}</p>
                    <StatusBadge status={row.progressStatus} />
                  </div>
                ))}
                {rows.length > 1 && (
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-expanded={expanded}
                    onClick={() => setExpanded(!expanded)}
                  >
                    {expanded
                      ? "Thu gọn"
                      : "Xem tất cả " + rows.length + " mốc"}
                  </Button>
                )}
              </div>
            );
          }}
        </Resource>
      )}
      <Button className="mt-auto" variant="secondary" onClick={view}>
        Xem nhóm
      </Button>
    </Card>
  );
}
