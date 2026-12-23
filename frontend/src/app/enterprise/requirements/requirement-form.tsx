"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader } from "@/components/ui/card";
import {
  InputField,
  SelectField,
  TextareaField,
} from "@/components/ui/form-field";
import { PageHeader } from "@/components/ui/page-header";
import {
  createEnterpriseRequirement,
  updateEnterpriseRequirement,
  type EnterpriseRequirement,
  type RequirementStatus,
} from "./requirements";

interface MilestoneDraft {
  key: string;
  title: string;
  deliverableDescription: string;
  dueOffsetDays: string;
}

interface RequirementFormProps {
  mode: "create" | "edit";
  initialData?: EnterpriseRequirement;
}

function toDateInputValue(iso: string | null | undefined): string {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return d.toISOString().slice(0, 10);
}

function toIsoEndOfDay(dateStr: string): string | null {
  if (!dateStr.trim()) return null;
  return `${dateStr.trim()}T23:59:59Z`;
}

function createEmptyMilestone(index: number): MilestoneDraft {
  return {
    key: `ms-${Date.now()}-${index}-${Math.random().toString(36).slice(2, 6)}`,
    title: "",
    deliverableDescription: "",
    dueOffsetDays: String(index * 14),
  };
}

export function RequirementForm({ mode, initialData }: RequirementFormProps) {
  const router = useRouter();
  const [title, setTitle] = useState(initialData?.title ?? "");
  const [domainTag, setDomainTag] = useState(initialData?.domainTag ?? "");
  const [techStack, setTechStack] = useState(initialData?.techStack ?? "");
  const [objective, setObjective] = useState(initialData?.objective ?? "");
  const [description, setDescription] = useState(
    initialData?.description ?? ""
  );
  const [status, setStatus] = useState<RequirementStatus>(
    initialData?.status ?? "DRAFT"
  );
  const [registrationDeadline, setRegistrationDeadline] = useState(
    toDateInputValue(initialData?.registrationDeadline)
  );
  const [overallDeadline, setOverallDeadline] = useState(
    toDateInputValue(initialData?.overallDeadline)
  );
  const [milestones, setMilestones] = useState<MilestoneDraft[]>(() => {
    if (initialData?.milestones && initialData.milestones.length > 0) {
      return [...initialData.milestones]
        .sort((a, b) => a.orderIndex - b.orderIndex)
        .map((m, idx) => ({
          key: `existing-${m.id ?? idx}`,
          title: m.title,
          deliverableDescription: m.deliverableDescription ?? "",
          dueOffsetDays: String(m.dueOffsetDays),
        }));
    }
    return [createEmptyMilestone(1)];
  });

  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  function updateMilestone(
    index: number,
    patch: Partial<Omit<MilestoneDraft, "key">>
  ) {
    setMilestones((prev) =>
      prev.map((m, i) => (i === index ? { ...m, ...patch } : m))
    );
  }

  function addMilestone() {
    setMilestones((prev) => [...prev, createEmptyMilestone(prev.length + 1)]);
  }

  function removeMilestone(index: number) {
    setMilestones((prev) =>
      prev.length <= 1 ? prev : prev.filter((_, i) => i !== index)
    );
  }

  function moveMilestone(index: number, direction: -1 | 1) {
    setMilestones((prev) => {
      const target = index + direction;
      if (target < 0 || target >= prev.length) return prev;
      const next = [...prev];
      const [moved] = next.splice(index, 1);
      next.splice(target, 0, moved);
      return next;
    });
  }

  function validate(): Record<string, string> {
    const next: Record<string, string> = {};
    if (!title.trim()) {
      next.title = "Vui lòng nhập tiêu đề yêu cầu.";
    }
    if (!description.trim()) {
      next.description = "Vui lòng nhập mô tả bài toán.";
    }
    if (
      registrationDeadline &&
      overallDeadline &&
      overallDeadline < registrationDeadline
    ) {
      next.overallDeadline = "Thời hạn tổng thể phải sau hạn đăng ký.";
    }
    if (milestones.length === 0) {
      next.milestones = "Yêu cầu dự án phải có ít nhất 1 mốc thực hiện.";
    }
    milestones.forEach((m, idx) => {
      if (!m.title.trim()) {
        next[`milestone-title-${idx}`] = "Vui lòng nhập tên mốc dự án.";
      }
      const days = Number(m.dueOffsetDays);
      if (!Number.isInteger(days) || days < 1) {
        next[`milestone-days-${idx}`] = "Số ngày dự kiến phải từ 1 trở lên.";
      }
    });
    return next;
  }

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (saving) return;

    const validationErrors = validate();
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      setFormError("");
      return;
    }

    setSaving(true);
    setErrors({});
    setFormError("");

    const milestonePayloads = milestones.map((m, idx) => ({
      title: m.title.trim(),
      deliverableDescription: m.deliverableDescription.trim() || null,
      orderIndex: idx + 1,
      dueOffsetDays: Number(m.dueOffsetDays),
    }));

    try {
      if (mode === "create") {
        await createEnterpriseRequirement({
          title: title.trim(),
          objective: objective.trim() || null,
          description: description.trim(),
          domainTag: domainTag.trim() || null,
          techStack: techStack.trim() || null,
          status,
          registrationDeadline: toIsoEndOfDay(registrationDeadline),
          overallDeadline: toIsoEndOfDay(overallDeadline),
          milestones: milestonePayloads,
        });
      } else if (initialData) {
        await updateEnterpriseRequirement(initialData.id, {
          title: title.trim(),
          objective: objective.trim() || null,
          description: description.trim(),
          domainTag: domainTag.trim() || null,
          techStack: techStack.trim() || null,
          registrationDeadline: toIsoEndOfDay(registrationDeadline),
          overallDeadline: toIsoEndOfDay(overallDeadline),
          milestones: milestonePayloads,
        });
      }
      router.push("/enterprise/requirements");
    } catch (err) {
      if (err instanceof ApiClientError) {
        const mapped: Record<string, string> = {};
        for (const item of err.fieldErrors) {
          mapped[item.field] = item.message;
        }
        setErrors(mapped);
        setFormError(err.message);
      } else {
        setFormError("Lưu yêu cầu không thành công. Vui lòng thử lại.");
      }
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={mode === "create" ? "Tạo yêu cầu dự án" : "Chỉnh sửa yêu cầu"}
        actions={
          <Link
            href="/enterprise/requirements"
            className="inline-flex h-10 items-center justify-center rounded-full border border-white/25 bg-white/10 px-5 text-sm font-semibold text-white transition-colors hover:bg-white/20"
          >
            Quay lại danh sách
          </Link>
        }
      />

      <form
        noValidate
        onSubmit={handleSubmit}
        className="mx-auto max-w-4xl space-y-6"
      >
        <Card>
          <CardHeader title="Thông tin yêu cầu" />
          <CardContent className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <InputField
                id="title"
                label="Tiêu đề yêu cầu"
                required
                maxLength={255}
                placeholder="VD: Hệ thống đối soát hóa đơn AI"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                error={errors.title}
              />
            </div>

            <InputField
              id="domainTag"
              label="Lĩnh vực"
              maxLength={100}
              placeholder="VD: AI & Dữ liệu, Ứng dụng Web"
              value={domainTag}
              onChange={(e) => setDomainTag(e.target.value)}
              error={errors.domainTag}
            />

            <InputField
              id="techStack"
              label="Công nghệ yêu cầu"
              maxLength={255}
              placeholder="VD: Next.js, Spring Boot, PostgreSQL"
              value={techStack}
              onChange={(e) => setTechStack(e.target.value)}
              error={errors.techStack}
            />

            <InputField
              id="registrationDeadline"
              type="date"
              label="Hạn đăng ký"
              value={registrationDeadline}
              onChange={(e) => setRegistrationDeadline(e.target.value)}
              error={errors.registrationDeadline}
            />

            <InputField
              id="overallDeadline"
              type="date"
              label="Thời hạn tổng thể"
              value={overallDeadline}
              onChange={(e) => setOverallDeadline(e.target.value)}
              error={errors.overallDeadline}
            />

            {mode === "create" && (
              <SelectField
                id="status"
                label="Trạng thái khởi tạo"
                value={status}
                onChange={(e) => setStatus(e.target.value as RequirementStatus)}
              >
                <option value="DRAFT">Bản nháp</option>
                <option value="PUBLISHED">Đang công khai</option>
              </SelectField>
            )}

            <div className="sm:col-span-2">
              <TextareaField
                id="objective"
                label="Mục tiêu dự án"
                rows={2}
                maxLength={5000}
                placeholder="Kết quả kỳ vọng khi hoàn thành"
                value={objective}
                onChange={(e) => setObjective(e.target.value)}
                error={errors.objective}
              />
            </div>

            <div className="sm:col-span-2">
              <TextareaField
                id="description"
                label="Mô tả bài toán"
                required
                rows={4}
                placeholder="Mô tả chi tiết nghiệp vụ, đầu vào và đầu ra mong muốn"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                error={errors.description}
              />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader
            title={`Bộ mốc dự án gốc (${milestones.length})`}
            action={
              <Button
                type="button"
                variant="ocean"
                className="h-9 px-4"
                onClick={addMilestone}
              >
                + Thêm mốc
              </Button>
            }
          />
          <CardContent className="space-y-4">
            {errors.milestones && (
              <p className="text-xs text-red-600">{errors.milestones}</p>
            )}

            {milestones.map((ms, idx) => (
              <div
                key={ms.key}
                className="rounded-xl border border-border bg-surface-muted/50 p-4"
              >
                <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-bold text-ocean-dark">
                    <span className="grid size-6 place-items-center rounded-full bg-ocean text-xs text-white">
                      {idx + 1}
                    </span>
                    Mốc {idx + 1}
                  </span>
                  <div className="flex items-center gap-1.5">
                    <Button
                      type="button"
                      variant="outline"
                      className="h-7 px-2.5 text-xs"
                      disabled={idx === 0}
                      onClick={() => moveMilestone(idx, -1)}
                    >
                      Lên
                    </Button>
                    <Button
                      type="button"
                      variant="outline"
                      className="h-7 px-2.5 text-xs"
                      disabled={idx === milestones.length - 1}
                      onClick={() => moveMilestone(idx, 1)}
                    >
                      Xuống
                    </Button>
                    <Button
                      type="button"
                      variant="danger"
                      className="h-7 px-2.5 text-xs"
                      disabled={milestones.length <= 1}
                      onClick={() => removeMilestone(idx)}
                    >
                      Xóa mốc
                    </Button>
                  </div>
                </div>

                <div className="grid gap-3 sm:grid-cols-[1fr_180px]">
                  <InputField
                    id={`milestone-title-${idx}`}
                    label={`Tên mốc ${idx + 1}`}
                    required
                    maxLength={255}
                    placeholder="VD: Phân tích & Thiết kế hệ thống"
                    value={ms.title}
                    onChange={(e) =>
                      updateMilestone(idx, { title: e.target.value })
                    }
                    error={errors[`milestone-title-${idx}`]}
                  />
                  <InputField
                    id={`milestone-days-${idx}`}
                    type="number"
                    min={1}
                    label={`Hạn dự kiến mốc ${idx + 1} (ngày)`}
                    required
                    value={ms.dueOffsetDays}
                    onChange={(e) =>
                      updateMilestone(idx, { dueOffsetDays: e.target.value })
                    }
                    error={errors[`milestone-days-${idx}`]}
                  />
                  <div className="sm:col-span-2">
                    <TextareaField
                      id={`milestone-deliverable-${idx}`}
                      label={`Yêu cầu bàn giao mốc ${idx + 1}`}
                      rows={2}
                      maxLength={5000}
                      placeholder="Tài liệu, mã nguồn hoặc bản demo cần nộp"
                      value={ms.deliverableDescription}
                      onChange={(e) =>
                        updateMilestone(idx, {
                          deliverableDescription: e.target.value,
                        })
                      }
                    />
                  </div>
                </div>
              </div>
            ))}
          </CardContent>
        </Card>

        {formError && (
          <p
            role="alert"
            className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700"
          >
            {formError}
          </p>
        )}

        <div className="flex flex-wrap items-center justify-end gap-3">
          <Link
            href="/enterprise/requirements"
            className="inline-flex h-10 items-center justify-center rounded-full border border-border bg-surface px-5 text-sm font-semibold text-ocean hover:bg-surface-muted"
          >
            Hủy bỏ
          </Link>
          <Button type="submit" loading={saving}>
            {mode === "create" ? "Lưu yêu cầu" : "Lưu thay đổi"}
          </Button>
        </div>
      </form>
    </div>
  );
}
