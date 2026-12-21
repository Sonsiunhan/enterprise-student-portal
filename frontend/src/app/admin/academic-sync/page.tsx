"use client";
import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { SelectField } from "@/components/ui/form-field";
import { CardHeader } from "@/components/ui/card";
import { Gate, useAction, useQuery, Table, date } from "../_shared/controls";
type Result = {
  snapshotId: string;
  semester: string;
  syncedAt: string;
  lecturersCreated: number;
  lecturersUpdated: number;
  studentsCreated: number;
  studentsUpdated: number;
  classesCreated: number;
  classesUpdated: number;
  enrollmentsAdded: number;
  status: string;
};
const path = "/admin/academic-sync";
export default function Page() {
  return (
    <Gate permission="ACADEMIC_SYNC">
      <Sync />
    </Gate>
  );
}
function Sync() {
  const semesters = useQuery<string[]>(path + "/semesters"),
    history = useQuery<Result[]>(path + "/history");
  const [result, set] = useState<Result>(),
    { busy, run, feedback } = useAction();
  return (
    <div className="space-y-5">
      <PageHeader
        title="Đồng bộ dữ liệu đào tạo"
        stats={
          history.data?.length
            ? [{ label: "Lần gần nhất", value: date(history.data[0].syncedAt) }]
            : []
        }
      />
      <Card className="space-y-3 p-5">
        {!semesters.data ? (
          semesters.placeholder
        ) : !semesters.data.length ? (
          <EmptyState title="Chưa có học kỳ để đồng bộ" />
        ) : (
          <form
            className="flex flex-wrap items-end gap-4"
            onSubmit={(e) => {
              e.preventDefault();
              const semester = new FormData(e.currentTarget).get("semester");
              if (!semester) return;
              set(undefined);
              void run(
                async () => {
                  const data = await apiClient.post<Result>(
                    path + "?semester=" + encodeURIComponent(String(semester))
                  );
                  set(data);
                  history.reload();
                },
                "Đã đồng bộ học kỳ " + semester + "."
              );
            }}
          >
            <SelectField
              id="semester"
              label="Học kỳ"
              name="semester"
              disabled={busy}
            >
              {semesters.data.map((s) => (
                <option key={s}>{s}</option>
              ))}
            </SelectField>
            <Button type="submit" loading={busy}>
              {busy ? "Đang đồng bộ…" : "Đồng bộ dữ liệu đào tạo"}
            </Button>
          </form>
        )}
        {feedback}
      </Card>
      {result && (
        <section
          aria-label="Kết quả đồng bộ"
          className="grid gap-4 sm:grid-cols-3"
        >
          {[
            ["Lớp học phần", result.classesCreated, result.classesUpdated],
            ["Giảng viên", result.lecturersCreated, result.lecturersUpdated],
            ["Sinh viên", result.studentsCreated, result.studentsUpdated],
          ].map(([name, created, updated]) => (
            <Card key={name} className="space-y-2 p-5">
              <h2 className="font-semibold text-ocean">
                {name} · {result.semester}
              </h2>
              <p className="text-3xl font-bold">
                {Number(created) + Number(updated)}
              </p>
              <p className="text-sm">
                {created} thêm mới · {updated} cập nhật
              </p>
            </Card>
          ))}
        </section>
      )}
      <Card>
        <CardHeader
          title="Lịch sử đồng bộ"
          action={
            <Button
              size="sm"
              variant="outline"
              disabled={busy}
              onClick={history.reload}
            >
              Làm mới
            </Button>
          }
        />
        {!history.data ? (
          history.placeholder
        ) : !history.data.length ? (
          <EmptyState title="Chưa có lần đồng bộ nào" />
        ) : (
          <Table
            heads={[
              "Thời gian",
              "Học kỳ",
              "Lớp học phần",
              "Giảng viên",
              "Sinh viên",
              "Lượt ghi danh mới",
            ]}
          >
            {history.data.map((x) => (
              <tr key={x.snapshotId + x.syncedAt}>
                <td>{date(x.syncedAt)}</td>
                <td>{x.semester}</td>
                <td>{x.classesCreated + x.classesUpdated}</td>
                <td>{x.lecturersCreated + x.lecturersUpdated}</td>
                <td>{x.studentsCreated + x.studentsUpdated}</td>
                <td>{x.enrollmentsAdded}</td>
              </tr>
            ))}
          </Table>
        )}
      </Card>
    </div>
  );
}
