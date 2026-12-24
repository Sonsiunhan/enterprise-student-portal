"use client";
import { useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { useToast } from "@/contexts/toast-context";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { EmptyState } from "@/components/ui/empty-state";
import { SelectField } from "@/components/ui/form-field";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Resource } from "./resource";
import { Create, Editor, type Finish } from "./editor";
import {
  canModify,
  courseLabel,
  endpoint,
  errorText,
  statuses,
  type Assignment,
  type Course,
} from "./model";

export default function AssignmentsPage() {
  const { hasPermission } = useAuth();
  if (!hasPermission("ASSIGNMENT_MANAGE"))
    return <EmptyState title="Bạn không có quyền quản lý bài tập." />;
  const canCreate =
    hasPermission("REQUIREMENT_RECEIVE") && hasPermission("REQUIREMENT_SEARCH");
  return (
    <Resource<Course[]> path="/lecturer/classes">
      {(classes) => (
        <Board
          key={String(canCreate)}
          classes={classes}
          canCreate={canCreate}
        />
      )}
    </Resource>
  );
}

function Board({
  classes,
  canCreate,
}: {
  classes: Course[];
  canCreate: boolean;
}) {
  const toast = useToast();
  const semesters = [...new Set(classes.map((c) => c.semester))].sort((a, b) =>
    b.localeCompare(a)
  );
  const latestSemester = semesters[0] ?? "";
  const [semester, setSemester] = useState(latestSemester);
  const [course, setCourse] = useState("");
  const [status, setStatus] = useState("");
  const [view, setView] = useState<"list" | "create" | number>("list");
  const [busy, setBusy] = useState(false);
  const visibleClasses = semester
    ? classes.filter((c) => c.semester === semester)
    : classes;
  const activeClasses = latestSemester
    ? classes.filter((c) => c.semester === latestSemester)
    : classes;
  function finish(msg = "") {
    setBusy(false);
    if (msg) {
      toast.success(msg);
      setStatus("");
      setCourse("");
    }
    setView("list");
  }
  if (view === "create")
    return (
      <div className="space-y-5">
        <PageHeader title="Giao bài tập mới" />
        <Create
          classes={activeClasses.length ? activeClasses : classes}
          initial={course}
          finish={finish}
        />
      </div>
    );
  if (typeof view === "number")
    return (
      <div className="space-y-5">
        <PageHeader title="Chi tiết bài tập" />
        <Resource<Assignment> path={endpoint + "/" + view}>
          {(item) => <Details item={item} finish={finish} onBusy={setBusy} />}
        </Resource>
        <Button disabled={busy} variant="outline" onClick={() => finish()}>
          ← Danh sách bài tập
        </Button>
      </div>
    );
  const query = new URLSearchParams();
  if (course) query.set("courseClassId", course);
  if (status) query.set("status", status);
  const create = canCreate && activeClasses.length > 0 && (
    <Button onClick={() => setView("create")}>+ Giao bài tập mới</Button>
  );
  return (
    <div className="space-y-5">
      <PageHeader
        title="Bài tập lớp"
        stats={[
          { label: "Lớp học phần", value: String(visibleClasses.length) },
          ...(latestSemester
            ? [{ label: "Học kỳ hiện hành", value: latestSemester }]
            : []),
        ]}
        actions={create}
      />
      {!classes.length ? (
        <EmptyState title="Bạn chưa phụ trách lớp học phần nào" />
      ) : (
        <>
          <Card className="grid gap-4 p-4 sm:grid-cols-3">
            <SelectField
              label="Học kỳ"
              id="semester-filter"
              value={semester}
              onChange={(e) => {
                setSemester(e.target.value);
                setCourse("");
              }}
            >
              <option value="">Tất cả học kỳ</option>
              {semesters.map((sem) => (
                <option key={sem} value={sem}>
                  {sem === latestSemester
                    ? `${sem} (Hiện hành)`
                    : `${sem} (Lưu trữ)`}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Lớp học phần"
              id="class-filter"
              value={course}
              onChange={(e) => setCourse(e.target.value)}
            >
              <option value="">Tất cả lớp</option>
              {visibleClasses.map((c) => (
                <option key={c.id} value={c.id}>
                  {courseLabel(c)}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Trạng thái"
              id="status"
              value={status}
              onChange={(e) => setStatus(e.target.value)}
            >
              <option value="">Tất cả trạng thái</option>
              {Object.entries(statuses).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </SelectField>
          </Card>
          <Resource<Assignment[]>
            path={endpoint + (query.size ? "?" + query : "")}
          >
            {(allItems) => {
              const items = semester
                ? allItems.filter((item) => item.semester === semester)
                : allItems;
              return items.length ? (
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                  {items.map((item) => (
                    <Card
                      key={item.id}
                      role="button"
                      tabIndex={0}
                      onClick={() => setView(item.id)}
                      onKeyDown={(e) => {
                        if (e.key === "Enter" || e.key === " ") {
                          e.preventDefault();
                          setView(item.id);
                        }
                      }}
                      className="interactive-card flex min-w-0 flex-col gap-3 p-5 text-sm wrap-anywhere"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span className="rounded-full bg-primary-soft px-3 py-1 font-semibold text-primary-soft-foreground">
                          {item.classCode}
                        </span>
                        <Badge status={item.status} />
                      </div>
                      <div>
                        <h2 className="text-lg font-bold text-ocean-dark">
                          {item.title}
                        </h2>
                        <p className="text-muted">
                          {item.courseName} · {item.semester}
                          {latestSemester && item.semester !== latestSemester
                            ? " (Lưu trữ)"
                            : ""}
                        </p>
                      </div>
                      <p>
                        {item.enterpriseName} · {item.requirementTitle}
                      </p>
                      <p className="mt-auto border-t border-border pt-3 text-muted">
                        {item.milestones.length} mốc · Nhóm {item.minGroupSize}–
                        {item.maxGroupSize} thành viên
                      </p>
                    </Card>
                  ))}
                </div>
              ) : (
                <EmptyState
                  title="Chưa có bài tập phù hợp"
                  action={
                    course || status ? (
                      <Button
                        onClick={() => {
                          setCourse("");
                          setStatus("");
                        }}
                      >
                        Xóa bộ lọc
                      </Button>
                    ) : undefined
                  }
                />
              );
            }}
          </Resource>
        </>
      )}
    </div>
  );
}
function Badge({ status }: { status: Assignment["status"] }) {
  return status === "ACTIVE" ? (
    <StatusBadge status="ACTIVE" />
  ) : (
    <span className={status === "CANCELLED" ? "text-red-700" : "text-ocean"}>
      {statuses[status]}
    </span>
  );
}
function Details({
  item,
  finish,
  onBusy,
}: {
  item: Assignment;
  finish: Finish;
  onBusy: (value: boolean) => void;
}) {
  const [edit, setEdit] = useState(false);
  const [confirm, setConfirm] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const editable = canModify(item);
  async function cancel() {
    if (!editable || saving) return;
    setSaving(true);
    onBusy(true);
    try {
      await apiClient.delete(endpoint + "/" + item.id);
      finish("Đã hủy bài tập.");
    } catch (e) {
      setError(errorText(e));
      setConfirm(false);
      setSaving(false);
      onBusy(false);
    }
  }
  if (edit)
    return (
      <Editor
        existing={item}
        onBusy={onBusy}
        finish={(msg) => (msg ? finish(msg) : setEdit(false))}
      />
    );
  return (
    <div className="space-y-4 wrap-anywhere">
      <Card className="space-y-3 p-6">
        <Badge status={item.status} />
        <h2 className="text-xl font-semibold text-ocean">{item.title}</h2>
        <p>{courseLabel(item)}</p>
        <p>
          {item.requirementTitle} · {item.enterpriseName}
        </p>
        <p className="whitespace-pre-wrap">{item.instructions}</p>
        <p>
          Nhóm {item.minGroupSize}–{item.maxGroupSize} thành viên{" "}
          {item.groupLocked && "· Đã khóa nhóm"}
        </p>
        <p>Tối đa {item.maxSubmissionsPerMilestone} lượt nộp mỗi mốc</p>
        {item.hasSubmissions && (
          <p>Đã có nhóm nộp bài. Không thể sửa hoặc hủy bài tập.</p>
        )}
      </Card>
      <Card className="space-y-4 p-6">
        <h2 className="font-bold">Mốc thực hiện</h2>
        {item.milestones.map((m) => (
          <div
            key={m.orderIndex}
            className="space-y-1 border-l-4 border-primary pl-4"
          >
            <strong>
              {m.orderIndex}. {m.title}
            </strong>
            <p className="whitespace-pre-wrap">{m.deliverableDescription}</p>
            <p className="text-sm text-muted">
              Hạn nộp · {new Date(m.dueAt).toLocaleString("vi-VN")} · Tối đa{" "}
              {m.maxSubmissions} lượt nộp
            </p>
          </div>
        ))}
      </Card>
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      <div className="flex flex-wrap gap-3">
        {editable && (
          <Button disabled={confirm} onClick={() => setEdit(true)}>
            Cập nhật bài tập
          </Button>
        )}
        {editable && (
          <Button variant="danger" onClick={() => setConfirm(true)}>
            Hủy bài tập
          </Button>
        )}
      </div>
      <ConfirmDialog
        open={confirm}
        title="Hủy bài tập?"
        description={item.title + " · " + item.classCode}
        loading={saving}
        onConfirm={cancel}
        onCancel={() => setConfirm(false)}
      />
    </div>
  );
}
