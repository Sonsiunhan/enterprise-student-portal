"use client";

import { useRef, useState } from "react";
import Link from "next/link";
import { ApiClientError, apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { InputField, TextareaField } from "@/components/ui/form-field";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  formatFileSize,
  uploadEnterpriseProof,
  validateProofFile,
} from "./upload-proof";

interface EnterpriseProfileResponse {
  userId: number;
  email: string;
  fullName: string;
  phone: string | null;
  companyName: string;
  taxCode: string;
  representativeName: string;
  website: string | null;
  description: string | null;
  verificationStatus: string;
  proofFileId: number | null;
  proofFileName: string | null;
}

interface FormValues {
  companyName: string;
  taxCode: string;
  representativeName: string;
  fullName: string;
  email: string;
  phone: string;
  password: string;
  confirmPassword: string;
  website: string;
  description: string;
}

type FieldErrors = Partial<Record<keyof FormValues | "proofFile", string>>;

const INITIAL_VALUES: FormValues = {
  companyName: "",
  taxCode: "",
  representativeName: "",
  fullName: "",
  email: "",
  phone: "",
  password: "",
  confirmPassword: "",
  website: "",
  description: "",
};

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function validateForm(values: FormValues, proofFile: File | null): FieldErrors {
  const errors: FieldErrors = {};

  if (!values.companyName.trim()) {
    errors.companyName = "Vui lòng nhập tên doanh nghiệp.";
  }
  if (!values.taxCode.trim()) {
    errors.taxCode = "Vui lòng nhập mã số thuế.";
  }
  if (!values.representativeName.trim()) {
    errors.representativeName = "Vui lòng nhập tên người đại diện.";
  }
  if (!values.fullName.trim()) {
    errors.fullName = "Vui lòng nhập họ tên người phụ trách.";
  }
  if (!values.email.trim()) {
    errors.email = "Vui lòng nhập email liên hệ.";
  } else if (!EMAIL_PATTERN.test(values.email.trim())) {
    errors.email = "Email không đúng định dạng.";
  }
  if (!values.password) {
    errors.password = "Vui lòng nhập mật khẩu.";
  } else if (values.password.length < 8 || values.password.length > 100) {
    errors.password = "Mật khẩu phải từ 8 đến 100 ký tự.";
  }
  if (values.confirmPassword !== values.password) {
    errors.confirmPassword = "Mật khẩu xác nhận không khớp.";
  }

  const fileError = validateProofFile(proofFile);
  if (fileError) {
    errors.proofFile = fileError;
  }

  return errors;
}

export default function RegisterEnterprisePage() {
  const [values, setValues] = useState<FormValues>(INITIAL_VALUES);
  const [proofFile, setProofFile] = useState<File | null>(null);
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [createdProfile, setCreatedProfile] =
    useState<EnterpriseProfileResponse | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  function updateField<K extends keyof FormValues>(key: K, value: string) {
    setValues((prev) => ({ ...prev, [key]: value }));
    if (fieldErrors[key]) {
      setFieldErrors((prev) => ({ ...prev, [key]: undefined }));
    }
  }

  function handleFileChange(file: File | null) {
    setProofFile(file);
    const error = file ? validateProofFile(file) : undefined;
    setFieldErrors((prev) => ({ ...prev, proofFile: error }));
  }

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    const errors = validateForm(values, proofFile);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setFormError("");
      return;
    }

    setSubmitting(true);
    setFormError("");
    setFieldErrors({});

    try {
      const uploaded = await uploadEnterpriseProof(proofFile as File);
      const profile = await apiClient.post<EnterpriseProfileResponse>(
        "/enterprises/register",
        {
          email: values.email.trim(),
          password: values.password,
          fullName: values.fullName.trim(),
          phone: values.phone.trim() || null,
          companyName: values.companyName.trim(),
          taxCode: values.taxCode.trim(),
          representativeName: values.representativeName.trim(),
          website: values.website.trim() || null,
          description: values.description.trim() || null,
          proofFileId: uploaded.id,
        }
      );
      setCreatedProfile(profile);
    } catch (err) {
      if (err instanceof ApiClientError) {
        const nextFieldErrors: FieldErrors = {};
        for (const item of err.fieldErrors) {
          const key = item.field as keyof FieldErrors;
          nextFieldErrors[key] = item.message;
        }
        setFieldErrors(nextFieldErrors);
        setFormError(err.message);
      } else if (err instanceof Error) {
        setFormError(err.message);
      } else {
        setFormError("Đăng ký thất bại. Vui lòng thử lại.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (createdProfile) {
    return (
      <main className="grid min-h-screen place-items-center bg-gradient-to-tr from-ocean-soft via-background to-primary-soft px-5 py-12">
        <Card className="w-full max-w-xl overflow-hidden">
          <div className="bg-gradient-to-r from-ocean-dark to-ocean px-8 py-6 text-white">
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 font-bold">
                <span className="grid size-9 place-items-center rounded-xl bg-primary text-ocean-dark">
                  ES
                </span>
                Cổng dự án
              </div>
              <StatusBadge status="PENDING_VERIFICATION" />
            </div>
            <h1 className="mt-4 text-2xl font-bold">
              Đăng ký doanh nghiệp thành công
            </h1>
          </div>
          <div className="grid gap-5 p-8">
            <p className="text-sm leading-relaxed text-foreground">
              Hồ sơ của{" "}
              <span className="font-semibold text-ocean-dark">
                {createdProfile.companyName}
              </span>{" "}
              đã được tiếp nhận và đang ở trạng thái{" "}
              <span className="font-semibold">Chờ xác minh</span>. Quản trị viên
              sẽ kiểm tra minh chứng pháp lý và gửi email thông báo khi tài
              khoản được kích hoạt.
            </p>
            <dl className="grid gap-2.5 rounded-xl border border-border bg-surface-muted p-4 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-xs text-muted">Mã số thuế</dt>
                <dd className="font-semibold text-ocean-dark">
                  {createdProfile.taxCode}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-muted">Email đăng nhập</dt>
                <dd className="font-semibold text-ocean-dark">
                  {createdProfile.email}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-muted">Người đại diện</dt>
                <dd className="font-medium text-foreground">
                  {createdProfile.representativeName}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-muted">Tệp minh chứng</dt>
                <dd className="truncate font-medium text-foreground">
                  {createdProfile.proofFileName ?? proofFile?.name}
                </dd>
              </div>
            </dl>
            <div className="flex flex-wrap items-center justify-end gap-3">
              <Link
                href="/login"
                className="inline-flex h-10 items-center justify-center rounded-full bg-primary px-6 text-sm font-semibold text-primary-foreground shadow-sm transition-all hover:bg-primary-hover"
              >
                Quay về đăng nhập
              </Link>
            </div>
          </div>
        </Card>
      </main>
    );
  }

  return (
    <main className="grid min-h-screen place-items-center bg-gradient-to-tr from-ocean-soft via-background to-primary-soft px-5 py-10">
      <Card className="grid w-full max-w-5xl overflow-hidden lg:grid-cols-[320px_1fr]">
        <section className="flex flex-col justify-between bg-gradient-to-br from-ocean-dark to-ocean px-8 py-9 text-white">
          <div>
            <div className="flex items-center gap-3 font-bold">
              <span className="grid size-10 place-items-center rounded-xl bg-primary text-ocean-dark">
                ES
              </span>
              Cổng dự án
            </div>
            <h2 className="mt-8 text-2xl font-bold leading-snug">
              Đối tác Doanh nghiệp
            </h2>
            <ul className="mt-6 grid gap-3 text-sm text-white/90">
              <li className="flex items-start gap-2.5">
                <span className="mt-1.5 size-2 shrink-0 rounded-full bg-primary" />
                Đăng tải bài toán thực tế &amp; mốc dự án
              </li>
              <li className="flex items-start gap-2.5">
                <span className="mt-1.5 size-2 shrink-0 rounded-full bg-primary" />
                Trao đổi trực tiếp cùng Giảng viên &amp; Sinh viên
              </li>
              <li className="flex items-start gap-2.5">
                <span className="mt-1.5 size-2 shrink-0 rounded-full bg-primary" />
                Góp ý thực tiễn &amp; nghiệm thu theo từng mốc
              </li>
            </ul>
          </div>
          <div className="mt-8 border-t border-white/15 pt-5 text-sm">
            <span className="text-white/80">Đã có tài khoản? </span>
            <Link
              href="/login"
              className="font-semibold text-primary hover:underline"
            >
              Đăng nhập
            </Link>
          </div>
        </section>

        <form noValidate onSubmit={handleSubmit} className="grid gap-5 p-8">
          <h1 className="text-2xl font-bold text-ocean-dark">
            Đăng ký tài khoản Doanh nghiệp
          </h1>

          <div className="grid gap-4 sm:grid-cols-2">
            <InputField
              id="companyName"
              name="companyName"
              label="Tên doanh nghiệp"
              required
              maxLength={255}
              placeholder="Công ty TNHH ABC"
              value={values.companyName}
              onChange={(e) => updateField("companyName", e.target.value)}
              error={fieldErrors.companyName}
            />
            <InputField
              id="taxCode"
              name="taxCode"
              label="Mã số thuế"
              required
              maxLength={50}
              placeholder="0101234567"
              value={values.taxCode}
              onChange={(e) => updateField("taxCode", e.target.value)}
              error={fieldErrors.taxCode}
            />
            <InputField
              id="representativeName"
              name="representativeName"
              label="Người đại diện"
              required
              maxLength={150}
              placeholder="Nguyễn Văn A"
              value={values.representativeName}
              onChange={(e) =>
                updateField("representativeName", e.target.value)
              }
              error={fieldErrors.representativeName}
            />
            <InputField
              id="fullName"
              name="fullName"
              label="Người phụ trách"
              required
              maxLength={150}
              placeholder="Trần Thị B"
              value={values.fullName}
              onChange={(e) => updateField("fullName", e.target.value)}
              error={fieldErrors.fullName}
            />
            <InputField
              id="email"
              name="email"
              type="email"
              label="Email liên hệ"
              required
              maxLength={255}
              autoComplete="email"
              placeholder="lienhe@doanhnghiep.vn"
              value={values.email}
              onChange={(e) => updateField("email", e.target.value)}
              error={fieldErrors.email}
            />
            <InputField
              id="phone"
              name="phone"
              type="tel"
              label="Số điện thoại"
              maxLength={30}
              placeholder="0912345678"
              value={values.phone}
              onChange={(e) => updateField("phone", e.target.value)}
              error={fieldErrors.phone}
            />
            <InputField
              id="password"
              name="password"
              type={showPassword ? "text" : "password"}
              label="Mật khẩu"
              required
              minLength={8}
              maxLength={100}
              autoComplete="new-password"
              placeholder="Tối thiểu 8 ký tự"
              value={values.password}
              onChange={(e) => updateField("password", e.target.value)}
              error={fieldErrors.password}
            />
            <InputField
              id="confirmPassword"
              name="confirmPassword"
              type={showPassword ? "text" : "password"}
              label="Xác nhận mật khẩu"
              required
              autoComplete="new-password"
              placeholder="Nhập lại mật khẩu"
              value={values.confirmPassword}
              onChange={(e) => updateField("confirmPassword", e.target.value)}
              error={fieldErrors.confirmPassword}
            />
          </div>

          <label className="flex w-fit items-center gap-2 text-sm text-foreground">
            <input
              type="checkbox"
              checked={showPassword}
              onChange={(e) => setShowPassword(e.target.checked)}
            />
            Hiện mật khẩu
          </label>

          <InputField
            id="website"
            name="website"
            type="url"
            label="Website"
            maxLength={255}
            placeholder="https://doanhnghiep.vn"
            value={values.website}
            onChange={(e) => updateField("website", e.target.value)}
            error={fieldErrors.website}
          />

          <TextareaField
            id="description"
            name="description"
            label="Mô tả doanh nghiệp"
            rows={3}
            placeholder="Lĩnh vực hoạt động chính của doanh nghiệp"
            value={values.description}
            onChange={(e) => updateField("description", e.target.value)}
            error={fieldErrors.description}
          />

          <div className="flex flex-col gap-1.5">
            <label
              htmlFor="proofFile"
              className="text-sm font-medium text-foreground"
            >
              Tệp minh chứng pháp lý (PDF, JPG, PNG · tối đa 50 MB)
              <span className="ml-0.5 text-red-500">*</span>
            </label>
            <div
              className={`flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed px-4 py-3 ${
                fieldErrors.proofFile
                  ? "border-red-400 bg-red-50/40"
                  : "border-border bg-surface-muted/60"
              }`}
            >
              <input
                ref={fileInputRef}
                id="proofFile"
                name="proofFile"
                type="file"
                accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                className="text-sm text-foreground file:mr-3 file:rounded-full file:border-0 file:bg-ocean file:px-4 file:py-1.5 file:text-xs file:font-semibold file:text-white hover:file:bg-ocean-hover"
                onChange={(e) => handleFileChange(e.target.files?.[0] ?? null)}
              />
              {proofFile && (
                <div className="flex items-center gap-2 text-xs text-muted">
                  <span className="font-medium text-ocean-dark">
                    {formatFileSize(proofFile.size)}
                  </span>
                  <button
                    type="button"
                    className="font-semibold text-red-600 hover:underline"
                    onClick={() => {
                      handleFileChange(null);
                      if (fileInputRef.current) {
                        fileInputRef.current.value = "";
                      }
                    }}
                  >
                    Xóa tệp
                  </button>
                </div>
              )}
            </div>
            {fieldErrors.proofFile && (
              <p className="text-xs text-red-600">{fieldErrors.proofFile}</p>
            )}
          </div>

          {formError && (
            <p
              role="alert"
              className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700"
            >
              {formError}
            </p>
          )}

          <div className="flex flex-wrap items-center justify-end gap-3 pt-1">
            <Link
              href="/login"
              className="inline-flex h-10 items-center justify-center rounded-full border border-border px-5 text-sm font-semibold text-ocean hover:bg-surface-muted"
            >
              Hủy
            </Link>
            <Button type="submit" loading={submitting}>
              Gửi đăng ký
            </Button>
          </div>
        </form>
      </Card>
    </main>
  );
}
