"use client";
import { useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { SelectField } from "@/components/ui/form-field";
import { EmptyState } from "@/components/ui/empty-state";
import { ProgressBar } from "@/components/ui/progress-bar";
import { StatusBadge } from "@/components/ui/status-badge";
import { Load } from "./shared";
import { History } from "./review";
import { Settings } from "./settings";
import { acceptanceByGroup, report, exportGrades } from "./report";
import {
  dateLabel,
  message,
  type Assignment,
  type Course,
  type Group,
  type Milestone,
  type Grade,
} from "./model";

export default function GradingPage() {
  const { hasPermission } = useAuth();
  const [course, setCourse] = useState("");
  if (!hasPermission("ASSIGNMENT_MANAGE"))
    return <EmptyState title="Bạn không có quyền tra cứu lớp và bài tập." />;
  const grading = hasPermission("ACADEMIC_GRADING");
  return (
    <div className="space-y-5">
      <PageHeader title="Theo dõi và chấm điểm" />
      <Load<Course[]> path="/lecturer/classes">
        {(classes) =>
          classes.length ? (
            <ClassFilter
              classes={classes}
              course={course}
              onSelectCourse={setCourse}
            />
          ) : (
            <EmptyState title="Chưa có lớp học phần" />
          )
        }
      </Load>
      {course && (
        <Load<Assignment[]>
          path={"/lecturer/assignments?courseClassId=" + course}
        >
          {(items) =>
            items.length ? (
              <Assignments items={items} grading={grading} />
            ) : (
              <EmptyState title="Lớp chưa có bài tập" />
            )
          }
        </Load>
      )}
    </div>
  );
}

function ClassFilter({
  classes,
  course,
  onSelectCourse,
}: {
  classes: Course[];
  course: string;
  onSelectCourse: (value: string) => void;
}) {
  const semesters = [...new Set(classes.map((c) => c.semester))].sort((a, b) =>
    b.localeCompare(a)
  );
  const latestSemester = semesters[0] ?? "";
  const [semester, setSemester] = useState(latestSemester);
  const visibleClasses = semester
    ? classes.filter((c) => c.semester === semester)
    : classes;

  return (
    <Card className="grid gap-4 p-4 sm:grid-cols-2">
      <SelectField
        id="grading-semester"
        label="Học kỳ"
        value={semester}
        onChange={(e) => {
          setSemester(e.target.value);
          onSelectCourse("");
        }}
      >
        <option value="">Tất cả học kỳ</option>
        {semesters.map((sem) => (
          <option key={sem} value={sem}>
            {sem === latestSemester ? `${sem} (Hiện hành)` : `${sem} (Lưu trữ)`}
          </option>
        ))}
      </SelectField>
      <SelectField
        id="course"
        label="Lớp học phần"
        value={course}
        onChange={(e) => onSelectCourse(e.target.value)}
      >
        <option value="">Chọn lớp học phần</option>
        {visibleClasses.map((c) => (
          <option key={c.id} value={c.id}>
            {c.classCode} · {c.courseName} · {c.semester}
          </option>
        ))}
      </SelectField>
    </Card>
  );
}
function Assignments({
  items,
  grading,
}: {
  items: Assignment[];
  grading: boolean;
}) {
  const [id, setId] = useState("");
  const [tasks, setTasks] = useState(items);
  const selected = tasks.find((a) => String(a.id) === id);
  return (
    <>
      <Card className="p-4">
        <SelectField
          label="Bài tập"
          id="assignment"
          value={id}
          onChange={(e) => setId(e.target.value)}
        >
          <option value="">Chọn bài tập</option>
          {tasks.map((t) => (
            <option key={t.id} value={t.id}>
              {t.title}
              {t.status === "CANCELLED"
                ? " · Đã hủy"
                : t.status === "COMPLETED"
                  ? " · Đã hoàn thành"
                  : ""}
            </option>
          ))}
        </SelectField>
      </Card>
      {selected && (
        <Workspace
          key={id}
          task={selected}
          setTask={(updated) =>
            setTasks((list) =>
              list.map((t) => (t.id === updated.id ? updated : t))
            )
          }
          grading={grading}
        />
      )}
    </>
  );
}
function Workspace({
  task,
  setTask,
  grading,
}: {
  task: Assignment;
  setTask: (updated: Assignment) => void;
  grading: boolean;
}) {
  const [id, setId] = useState("");
  const [mode, setMode] = useState<"deadline" | "limit">();
  const [notice, setNotice] = useState("");
  const [format, setFormat] = useState<"CSV" | "XLSX">();
  const [error, setError] = useState("");
  const m = task.milestones.find((row) => String(row.id) === id);
  async function saveFile(type: "CSV" | "XLSX") {
    if (format) return;
    setFormat(type);
    setError("");
    try {
      await exportGrades(task.id, type);
    } catch (e) {
      setError(message(e));
    } finally {
      setFormat(undefined);
    }
  }
  return (
    <>
      <Card className="space-y-4 p-4">
        <div className="flex flex-wrap items-end gap-3">
          <div className="min-w-0 flex-auto">
            {task.milestones.length ? (
              <SelectField
                label="Mốc dự án"
                id="milestone"
                value={id}
                onChange={(e) => {
                  setId(e.target.value);
                  setNotice("");
                }}
              >
                <option value="">Chọn mốc dự án</option>
                {task.milestones.map((row) => (
                  <option key={row.id} value={row.id}>
                    {row.orderIndex}. {row.title}
                  </option>
                ))}
              </SelectField>
            ) : (
              <p>Bài tập chưa có mốc.</p>
            )}
          </div>
          {grading &&
            (["CSV", "XLSX"] as const).map((type) => (
              <Button
                key={type}
                variant="ocean"
                disabled={!!format}
                loading={format === type}
                onClick={() => saveFile(type)}
              >
                Xuất {type}
              </Button>
            ))}
        </div>
        {error && (
          <p role="alert" className="text-red-700">
            {error}
          </p>
        )}
        {m && (
          <div className="flex flex-wrap items-center gap-3 border-t border-border pt-4 text-sm">
            <span className="mr-auto">
              Hạn nộp · {dateLabel(m.dueAt)} · Tối đa {m.maxSubmissions} lượt
              nộp
            </span>
            {task.status === "ACTIVE" && (
              <>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setMode("limit")}
                >
                  Điều chỉnh lượt nộp
                </Button>
                <Button size="sm" onClick={() => setMode("deadline")}>
                  Gia hạn mốc
                </Button>
              </>
            )}
          </div>
        )}
        {notice && <p role="status">{notice}</p>}
      </Card>
      {mode && m && (
        <Settings
          mode={mode}
          task={task}
          m={m}
          close={() => setMode(undefined)}
          update={(data, msg) => {
            setTask(data);
            setMode(undefined);
            setNotice(msg);
          }}
        />
      )}
      {!grading ? (
        <EmptyState title="Bạn không có quyền xem bài nộp hoặc chấm điểm." />
      ) : (
        m && <Progress taskId={task.id} m={m} key={m.id} />
      )}
    </>
  );
}
function Progress({ taskId, m }: { taskId: number; m: Milestone }) {
  const [revision, setRevision] = useState(0);
  const reload = (
    <Button
      variant="outline"
      size="sm"
      onClick={() => setRevision((n) => n + 1)}
    >
      Làm mới
    </Button>
  );
  return (
    <Load<Group[]>
      key={revision}
      path={"/lecturer/milestones/" + m.id + "/submissions"}
    >
      {(groups) =>
        groups.length ? (
          <Table initial={groups} taskId={taskId} m={m} reload={reload} />
        ) : (
          <EmptyState title="Chưa có nhóm hoạt động" action={reload} />
        )
      }
    </Load>
  );
}
function Table({
  initial,
  taskId,
  m,
  reload,
}: {
  initial: Group[];
  taskId: number;
  m: Milestone;
  reload: React.ReactNode;
}) {
  const [now] = useState(() => Date.now());
  const [groups, setGroups] = useState(initial);
  const [id, setId] = useState<number>();
  const selected = groups.find((g) => g.groupId === id);
  const [results, setResults] = useState<Map<number, string>>();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  async function acceptance() {
    setLoading(true);
    setError("");
    try {
      const response = await report(taskId, "CSV");
      setResults(acceptanceByGroup(await response.text(), m));
    } catch (e) {
      setError(message(e));
    } finally {
      setLoading(false);
    }
  }
  function update(grade: Grade) {
    setGroups((list) =>
      list.map((g) =>
        g.groupId === id
          ? {
              ...g,
              submissions: g.submissions.map((r) =>
                r.submission.id === grade.submissionId ? { ...r, grade } : r
              ),
            }
          : g
      )
    );
  }
  return (
    <Card className="min-w-0">
      <div className="flex flex-wrap items-center gap-3 p-5">
        <h2 className="mr-auto font-semibold text-ocean">
          Tiến độ nhóm · {groups.filter((g) => g.submissions.length).length}/
          {groups.length} đã nộp
        </h2>
        <Button
          variant="secondary"
          size="sm"
          loading={loading}
          onClick={acceptance}
        >
          Tra cứu nghiệm thu
        </Button>
        {reload}
      </div>
      {error && (
        <p role="alert" className="px-5 pb-4 text-red-700">
          {error}
        </p>
      )}
      <div className="overflow-x-auto rounded-b-2xl">
        <table className="w-full text-left text-sm">
          <thead className="bg-surface-muted text-ocean">
            <tr>
              {[
                "Nhóm",
                "Tiến độ",
                "Bài nộp",
                "Điểm mới nhất",
                "Nghiệm thu bản mới nhất",
                "Thao tác",
              ].map((t) => (
                <th className="p-4" key={t}>
                  {t}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {groups.map((g) => {
              const latest = g.submissions[0];
              const grade = latest?.grade;
              return (
                <tr key={g.groupId} className="border-t border-border">
                  <th className="p-4">{g.groupName}</th>
                  <td className="min-w-36 p-4">
                    <ProgressBar value={g.progress?.progressPercent ?? 0} />
                    {g.progress?.note && (
                      <p className="mt-1 max-w-52 wrap-anywhere text-xs text-muted">
                        {g.progress.note}
                      </p>
                    )}
                  </td>
                  <td className="p-4">
                    {latest ? (
                      <>
                        <StatusBadge status="SUBMITTED" />
                        <p>{g.submissions.length} phiên bản</p>
                      </>
                    ) : Date.parse(m.dueAt) < now ? (
                      <StatusBadge status="OVERDUE" />
                    ) : (
                      "Chưa nộp"
                    )}
                  </td>
                  <td className="p-4">
                    {grade ? (
                      <>
                        <strong>{grade.score}/10</strong>{" "}
                        <StatusBadge
                          status={
                            grade.published ? "GRADE_PUBLISHED" : "GRADE_DRAFT"
                          }
                        />
                      </>
                    ) : latest ? (
                      "Chưa chấm"
                    ) : (
                      "—"
                    )}
                  </td>
                  <td className="p-4">
                    {latest && results
                      ? (results.get(g.groupId) ?? "Không có dữ liệu")
                      : "—"}
                  </td>
                  <td className="p-4">
                    {latest && (
                      <Button size="sm" onClick={() => setId(g.groupId)}>
                        Xem bài nộp
                      </Button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {selected && (
        <History
          group={selected}
          onGrade={update}
          close={() => setId(undefined)}
        />
      )}
    </Card>
  );
}
