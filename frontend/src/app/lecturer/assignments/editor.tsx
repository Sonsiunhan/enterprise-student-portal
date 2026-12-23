import { useState, type FormEvent } from "react";
import { apiClient, ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import {
  InputField,
  TextareaField,
  SelectField,
} from "@/components/ui/form-field";
import { EmptyState } from "@/components/ui/empty-state";
import { Resource } from "./resource";
import {
  canModify,
  blank,
  courseLabel,
  endpoint,
  errorText,
  inherit,
  localTime,
  readForm,
  type Assignment,
  type Course,
  type Reception,
  type Source,
} from "./model";

export type Finish = (notice?: string) => void;
export function Create({
  classes,
  initial,
  finish,
}: {
  classes: Course[];
  initial: string;
  finish: Finish;
}) {
  const [ids, setIds] = useState<number[]>(initial ? [Number(initial)] : []);
  const [delivered, setDelivered] = useState<number[]>([]);
  const courses = classes.filter((c) => ids.includes(c.id));
  const [selected, setSelected] = useState("");
  const [busy, setBusy] = useState(false);
  return (
    <div className="mx-auto max-w-3xl space-y-4">
      <Button disabled={busy} variant="outline" onClick={() => finish()}>
        ← Danh sách bài tập
      </Button>
      <Resource<Reception[]> path="/requirements/received">
        {(list) => {
          if (!list.length)
            return (
              <EmptyState
                title="Chưa có yêu cầu đã tiếp nhận"
                action={
                  <Button onClick={() => finish()}>Xem bài tập lớp</Button>
                }
              />
            );
          const reception = list.find(
            (r) => String(r.receptionId) === selected
          );
          return (
            <>
              <Card className="grid gap-4 p-5 sm:grid-cols-2">
                <fieldset disabled={busy} className="min-w-0">
                  <legend className="text-sm font-medium">
                    Lớp học phần ({courses.length})
                  </legend>
                  <div className="mt-2 max-h-52 space-y-2 overflow-auto">
                    {classes.map((c) => (
                      <label
                        key={c.id}
                        className="flex items-center gap-2 text-sm"
                      >
                        <input
                          className="accent-ocean"
                          type="checkbox"
                          checked={ids.includes(c.id)}
                          disabled={delivered.includes(c.id)}
                          onChange={(e) =>
                            setIds(
                              e.target.checked
                                ? [...ids, c.id]
                                : ids.filter((id) => id !== c.id)
                            )
                          }
                        />
                        {courseLabel(c)}
                        {delivered.includes(c.id) && " · Đã giao"}
                      </label>
                    ))}
                  </div>
                </fieldset>
                <SelectField
                  id="reception"
                  label="Yêu cầu đã tiếp nhận"
                  required
                  disabled={busy || !courses.length || delivered.length > 0}
                  value={selected}
                  onChange={(e) => setSelected(e.target.value)}
                >
                  <option value="">Chọn yêu cầu</option>
                  {list.map((r) => (
                    <option key={r.receptionId} value={r.receptionId}>
                      {r.requirementTitle} · {r.companyName}
                    </option>
                  ))}
                </SelectField>
              </Card>
              {reception && (
                <Resource<Source>
                  path={"/requirements/" + reception.requirementId}
                >
                  {(source) => (
                    <Editor
                      origin={{
                        source,
                        courses,
                        delivered,
                        markDelivered: (id) =>
                          setDelivered((prev) => [...prev, id]),
                        receptionId: reception.receptionId,
                      }}
                      finish={finish}
                      onBusy={setBusy}
                    />
                  )}
                </Resource>
              )}
            </>
          );
        }}
      </Resource>
    </div>
  );
}
type EditorProps = (
  | { existing: Assignment; origin?: never }
  | {
      existing?: never;
      origin: {
        source: Source;
        courses: Course[];
        delivered: number[];
        markDelivered: (id: number) => void;
        receptionId: number;
      };
    }
) & { finish: Finish; onBusy?: (busy: boolean) => void };
export function Editor({ existing, origin, finish, onBusy }: EditorProps) {
  const [rows, setRows] = useState(() =>
    existing ? existing.milestones : inherit(origin.source, Date.now())
  );
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);
  const [failure, setFailure] = useState("");
  const [failures, setFailures] = useState<Record<number, string>>({});
  const pending =
    origin?.courses.filter((c) => !origin.delivered.includes(c.id)) ?? [];
  const field = (name: string) => ({ id: name, name, error: errors[name] });
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (saving || !rows.length || (origin && !pending.length)) return;
    const { errors, body } = readForm(
      new FormData(event.currentTarget),
      rows,
      existing
    );
    setErrors(errors);
    setFailure("");
    if (Object.keys(errors).length) return;
    setSaving(true);
    onBusy?.(true);
    try {
      if (existing) {
        const path = endpoint + "/" + existing.id;
        const latest = await apiClient.get<Assignment>(path);
        if (!canModify(latest)) {
          finish(
            latest.hasSubmissions
              ? "Không thể cập nhật vì đã có nhóm nộp bài."
              : "Không thể cập nhật bài tập đã hủy."
          );
          return;
        }
        await apiClient.put(path, body);
        finish("Đã cập nhật bài tập.");
        return;
      }
      setFailures({});
      let failed = false;
      for (const course of pending) {
        try {
          await apiClient.post(endpoint, {
            ...body,
            courseClassId: course.id,
            receptionId: origin.receptionId,
          });
          origin.markDelivered(course.id);
        } catch (e) {
          failed = true;
          const reason = errorText(e);
          setFailures((prev) => ({ ...prev, [course.id]: reason }));
          if (e instanceof ApiClientError && e.fieldErrors.length)
            setErrors(
              Object.fromEntries(e.fieldErrors.map((f) => [f.field, f.message]))
            );
        }
      }
      if (!failed) {
        finish(
          origin.courses.length === 1
            ? "Đã giao bài tập."
            : "Đã giao bài tập cho " +
                origin.courses.map((c) => c.classCode).join(", ") +
                "."
        );
        return;
      }
      setSaving(false);
      onBusy?.(false);
    } catch (e) {
      if (e instanceof ApiClientError)
        setErrors(
          Object.fromEntries(e.fieldErrors.map((f) => [f.field, f.message]))
        );
      setFailure(errorText(e));
      setSaving(false);
      onBusy?.(false);
    }
  }
  return (
    <form noValidate onSubmit={submit} className="mx-auto max-w-3xl">
      <fieldset disabled={saving} className="min-w-0 space-y-4">
        <Card className="space-y-4 p-5">
          {existing && (
            <p className="font-semibold text-ocean">
              {courseLabel(existing)} · {existing.requirementTitle}
            </p>
          )}
          <InputField
            {...field("title")}
            label="Tiêu đề bài tập"
            required
            defaultValue={existing ? existing.title : origin.source.title}
          />
          <TextareaField
            {...field("instructions")}
            label="Hướng dẫn thực hiện"
            defaultValue={existing?.instructions ?? ""}
          />
          <div className="grid gap-3 sm:grid-cols-3">
            <InputField
              {...field("minGroupSize")}
              label="Thành viên tối thiểu"
              type="number"
              min={1}
              required
              readOnly={existing?.groupLocked}
              defaultValue={existing?.minGroupSize ?? 1}
            />
            <InputField
              {...field("maxGroupSize")}
              label="Thành viên tối đa"
              type="number"
              min={1}
              required
              readOnly={existing?.groupLocked}
              defaultValue={existing?.maxGroupSize ?? 5}
            />
            <InputField
              {...field("maxSubmissionsPerMilestone")}
              label="Lượt nộp tối đa mỗi mốc"
              type="number"
              min={1}
              required
              defaultValue={existing?.maxSubmissionsPerMilestone ?? 3}
            />
          </div>
          {existing?.groupLocked && <p>Đã khóa quy mô nhóm.</p>}
        </Card>
        <h2 className="text-lg font-semibold">Mốc thực hiện ({rows.length})</h2>
        {rows.map((m, i) => {
          const name = "milestones[" + i + "].";
          const removable =
            rows.length > 1 &&
            i === rows.length - 1 &&
            (!existing?.hasSubmissions ||
              rows.length > existing.milestones.length);
          return (
            <Card key={i} className="space-y-3 p-5">
              <div className="flex items-center justify-between">
                <strong className="text-ocean">Mốc {i + 1}</strong>
                {removable && (
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => setRows(rows.slice(0, -1))}
                  >
                    Xóa mốc
                  </Button>
                )}
              </div>
              <InputField
                {...field(name + "title")}
                label={"Tiêu đề mốc " + (i + 1)}
                required
                defaultValue={m.title}
              />
              <TextareaField
                {...field(name + "deliverableDescription")}
                label="Mô tả sản phẩm"
                defaultValue={m.deliverableDescription ?? ""}
              />
              <div className="grid gap-3 sm:grid-cols-2">
                <InputField
                  {...field(name + "dueAt")}
                  label="Hạn nộp"
                  type="datetime-local"
                  required
                  defaultValue={localTime(m.dueAt)}
                />
                <InputField
                  {...field(name + "maxSubmissions")}
                  label="Lượt nộp tối đa riêng"
                  type="number"
                  min={1}
                  placeholder="Theo bài tập"
                  defaultValue={m.maxSubmissions ?? ""}
                />
              </div>
            </Card>
          );
        })}
        <Button
          variant="secondary"
          onClick={() => setRows([...rows, blank(rows.length + 1)])}
        >
          + Thêm mốc
        </Button>
        {origin && (
          <div aria-live="polite" className="space-y-2 text-sm">
            {!origin.courses.length && (
              <p className="text-red-700">Chọn ít nhất một lớp học phần.</p>
            )}
            {origin.courses.map((c) =>
              origin.delivered.includes(c.id) ? (
                <p className="rounded-xl bg-primary-soft p-3" key={c.id}>
                  {courseLabel(c)} · Đã giao thành công
                </p>
              ) : failures[c.id] ? (
                <p
                  key={c.id}
                  className="rounded-xl bg-surface p-3 text-red-700"
                >
                  <strong>{courseLabel(c)} · Giao thất bại</strong>{" "}
                  <span>{failures[c.id]}</span>
                </p>
              ) : null
            )}
          </div>
        )}
        {failure && (
          <p role="alert" className="text-red-700">
            {failure}
          </p>
        )}
        <div className="flex justify-end gap-2">
          {existing && (
            <Button variant="outline" onClick={() => finish()}>
              Bỏ qua
            </Button>
          )}
          <Button
            type="submit"
            disabled={!rows.length || Boolean(origin && !pending.length)}
            loading={saving}
          >
            {existing
              ? "Lưu thay đổi"
              : origin.delivered.length
                ? "Giao cho lớp chưa thành công (" + pending.length + ")"
                : "Giao bài tập"}
          </Button>
        </div>
      </fieldset>
    </form>
  );
}
