"use client";
import { Suspense, useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useAuth } from "@/contexts/auth-context";
import { useToast } from "@/contexts/toast-context";
import { apiClient, ApiClientError } from "@/lib/api-client";
import { ROLE_DISPLAY_LABEL } from "@/lib/role-routes";
import type { UserRole } from "@/types/api";
import { Button } from "@/components/ui/button";
import { PageHeader } from "@/components/ui/page-header";
import { Card, CardHeader } from "@/components/ui/card";
import { InputField, TextareaField } from "@/components/ui/form-field";

type Profile = {
  role: UserRole;
  email: string;
  fullName: string;
  phone: string | null;
  companyName?: string;
  representativeName?: string;
  website?: string;
  description?: string;
  department?: string;
  adminCode?: string;
  studentCode?: string;
  major?: string;
  cohort?: string;
  lecturerCode?: string;
  academicTitle?: string;
  taxCode?: string;
};

function message(e: unknown) {
  return e instanceof ApiClientError
    ? e.fieldErrors[0]?.message || e.message
    : "Không thể xử lý yêu cầu. Vui lòng thử lại.";
}

export default function ProfilePage() {
  return (
    <Suspense fallback={<p role="status">Đang tải hồ sơ…</p>}>
      <ProfileContent />
    </Suspense>
  );
}

function ProfileContent() {
  const searchParams = useSearchParams();
  const isPasswordTab = searchParams?.get("tab") === "password";
  const { refreshUser } = useAuth();
  const toast = useToast();
  const [profile, set] = useState<Profile>(),
    [loadError, fail] = useState(""),
    [revision, reload] = useState(0);
  const [busy, wait] = useState(""),
    [error, alert] = useState("");

  useEffect(() => {
    let active = true;
    apiClient.get<Profile>("/profile/me").then(
      (p) => {
        if (active) set(p);
      },
      (e) => {
        if (active) fail(message(e));
      }
    );
    return () => {
      active = false;
    };
  }, [revision]);

  function clear() {
    alert("");
  }

  async function submit(form: HTMLFormElement, kind: "me" | "password") {
    if (busy) return;
    clear();
    const data = Object.fromEntries(new FormData(form)) as Record<
      string,
      string
    >;
    if (kind === "password") {
      if (!data.currentPassword.trim() || !data.newPassword.trim())
        return alert("Nhập đầy đủ mật khẩu.");
      if (data.newPassword !== data.confirmPassword)
        return alert("Xác nhận mật khẩu không khớp.");
      if (data.newPassword === data.currentPassword)
        return alert("Hãy chọn mật khẩu khác mật khẩu hiện tại.");
    } else if (
      !data.fullName.trim() ||
      (profile?.role === "ENTERPRISE" &&
        (!data.companyName.trim() || !data.representativeName.trim()))
    )
      return alert("Vui lòng điền các trường bắt buộc.");
    wait(kind);
    try {
      if (kind === "me") {
        const updated = await apiClient.put<Profile>("/profile/me", data);
        set(updated);
        await refreshUser();
        toast.success(
          "Thông tin hồ sơ cá nhân đã được cập nhật.",
          "Đã lưu hồ sơ"
        );
      } else {
        await apiClient.put("/profile/password", data);
        form.reset();
        toast.success(
          "Mật khẩu tài khoản của bạn đã được thay đổi.",
          "Đổi mật khẩu thành công"
        );
      }
    } catch (e) {
      alert(message(e));
    } finally {
      wait("");
    }
  }

  const p = profile;

  function actions(kind: "me" | "password") {
    return (
      <div className="flex justify-end gap-3 pt-1">
        <Button type="reset" variant="outline" disabled={!!busy}>
          Hủy
        </Button>
        <Button type="submit" disabled={!!busy} loading={busy === kind}>
          {kind === "me" ? "Lưu hồ sơ" : "Đổi mật khẩu"}
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <PageHeader
        title={isPasswordTab ? "Đổi mật khẩu" : "Hồ sơ cá nhân"}
        stats={
          p
            ? [
                { label: "Vai trò", value: ROLE_DISPLAY_LABEL[p.role] },
                { label: "Email", value: p.email },
              ]
            : []
        }
      />
      {loadError ? (
        <div role="alert">
          {loadError}{" "}
          <Button
            onClick={() => {
              fail("");
              reload((n) => n + 1);
            }}
          >
            Thử lại
          </Button>
        </div>
      ) : !p ? (
        <p role="status">Đang tải hồ sơ…</p>
      ) : (
        <div className="animate-fade-up mx-auto max-w-2xl space-y-4">
          {error && (
            <p
              role="alert"
              className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
            >
              {error}
            </p>
          )}
          {isPasswordTab ? (
            <Card>
              <CardHeader title="Đổi mật khẩu đăng nhập" />
              <form
                className="grid gap-4 p-5"
                onSubmit={(e) => {
                  e.preventDefault();
                  void submit(e.currentTarget, "password");
                }}
                onReset={clear}
              >
                {[
                  ["currentPassword", "Mật khẩu hiện tại"],
                  ["newPassword", "Mật khẩu mới"],
                  ["confirmPassword", "Xác nhận mật khẩu mới"],
                ].map(([name, label]) => (
                  <InputField
                    key={name}
                    id={name}
                    type="password"
                    autoComplete={
                      name === "currentPassword"
                        ? "current-password"
                        : "new-password"
                    }
                    name={name}
                    label={label}
                    required
                    minLength={name === "currentPassword" ? undefined : 8}
                    maxLength={100}
                  />
                ))}
                {actions("password")}
              </form>
            </Card>
          ) : (
            <Card>
              <CardHeader title="Thông tin cá nhân" />
              <form
                className="grid gap-4 p-5"
                key={JSON.stringify(p)}
                onSubmit={(e) => {
                  e.preventDefault();
                  void submit(e.currentTarget, "me");
                }}
                onReset={clear}
              >
                <InputField
                  id="fullName"
                  label="Họ và tên"
                  name="fullName"
                  required
                  maxLength={150}
                  defaultValue={p.fullName}
                />
                <InputField
                  id="phone"
                  label="Số điện thoại"
                  type="tel"
                  name="phone"
                  maxLength={20}
                  defaultValue={p.phone ?? ""}
                />
                {Object.entries({
                  "Mã sinh viên": p.studentCode,
                  "Ngành học": p.major,
                  "Khóa học": p.cohort,
                  "Mã giảng viên": p.lecturerCode,
                  "Học hàm, học vị": p.academicTitle,
                  "Mã quản trị viên": p.adminCode,
                  "Mã số thuế": p.taxCode,
                }).map(
                  ([k, v]) =>
                    v && (
                      <p key={k} className="text-sm">
                        {k} · <strong>{v}</strong>
                      </p>
                    )
                )}
                {p.role === "ADMIN" && (
                  <InputField
                    id="department"
                    name="department"
                    label="Phòng ban"
                    maxLength={150}
                    defaultValue={p.department ?? ""}
                  />
                )}
                {p.role === "ENTERPRISE" && (
                  <>
                    <InputField
                      id="companyName"
                      name="companyName"
                      label="Tên doanh nghiệp"
                      required
                      maxLength={255}
                      defaultValue={p.companyName ?? ""}
                    />
                    <InputField
                      id="representativeName"
                      name="representativeName"
                      label="Người đại diện"
                      required
                      maxLength={150}
                      defaultValue={p.representativeName ?? ""}
                    />
                    <InputField
                      id="website"
                      name="website"
                      label="Trang web"
                      maxLength={255}
                      defaultValue={p.website ?? ""}
                    />
                    <TextareaField
                      id="description"
                      name="description"
                      label="Giới thiệu"
                      maxLength={5000}
                      defaultValue={p.description ?? ""}
                    />
                  </>
                )}
                {actions("me")}
              </form>
            </Card>
          )}
        </div>
      )}
    </div>
  );
}
