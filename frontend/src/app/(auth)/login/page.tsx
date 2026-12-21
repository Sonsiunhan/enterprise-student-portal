"use client";
import { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useAuth } from "@/contexts/auth-context";
import { ROLE_HOME_PATH } from "@/lib/role-routes";
import { ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { InputField } from "@/components/ui/form-field";
import { Card } from "@/components/ui/card";

export default function Login() {
  const { login, user, isLoading } = useAuth(),
    router = useRouter();
  const [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [visible, show] = useState(false);
  useEffect(() => {
    if (user) router.replace(ROLE_HOME_PATH[user.role]);
  }, [user, router]);
  return (
    <main className="grid min-h-screen place-items-center bg-gradient-to-tr from-ocean-soft via-background to-primary-soft px-5 py-12">
      <Card className="grid w-full max-w-4xl overflow-hidden md:grid-cols-2">
        <section className="relative flex flex-col justify-between overflow-hidden bg-gradient-to-br from-ocean-dark to-ocean px-8 py-9 text-white md:p-12">
          <div className="flex items-center gap-3 font-bold">
            <span className="grid size-10 place-items-center rounded-xl bg-primary text-ocean-dark">
              ES
            </span>
            Cổng dự án
          </div>
          <svg
            aria-hidden="true"
            viewBox="0 0 320 160"
            className="my-8 hidden w-full md:block"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
          >
            <path
              opacity=".55"
              d="M8 138H312M24 138V60L80 30V138M100 138V16H160V138M190 138V86H300V138M178 86L245 42L312 86Z"
            />
            <path
              stroke="var(--primary)"
              strokeWidth="6"
              d="M44 78H64M44 98H64M116 40H144M116 60H144M116 80H144M212 98V137M245 98V137M278 98V137"
            />
            <circle
              cx="266"
              cy="22"
              r="12"
              fill="var(--primary)"
              stroke="none"
            />
          </svg>
          <p className="mt-5 text-2xl font-bold leading-snug md:text-3xl">
            Kết nối doanh nghiệp
            <br />
            và sinh viên
          </p>
        </section>
        <form
          className="grid content-center gap-5 p-8 md:p-12"
          onSubmit={async (e) => {
            e.preventDefault();
            if (busy) return;
            const data = new FormData(e.currentTarget),
              email = String(data.get("email")).trim(),
              password = String(data.get("password"));
            if (!email || !password.trim())
              return setError("Vui lòng nhập email và mật khẩu.");
            setBusy(true);
            setError("");
            try {
              await login({ email, password });
            } catch (err) {
              setError(
                err instanceof ApiClientError
                  ? err.code === "ACCOUNT_LOCKED"
                    ? "Tài khoản tạm khóa sau 5 lần đăng nhập sai. Vui lòng thử lại sau 15 phút."
                    : err.message
                  : "Đăng nhập thất bại. Vui lòng thử lại."
              );
              setBusy(false);
            }
          }}
        >
          <h1 className="text-3xl font-bold text-ocean-dark">Đăng nhập</h1>
          <InputField
            label="Email"
            id="email"
            name="email"
            type="email"
            autoComplete="username"
            required
            placeholder="ten@example.com"
          />
          <InputField
            label="Mật khẩu"
            id="password"
            name="password"
            autoComplete="current-password"
            type={visible ? "text" : "password"}
            required
          />
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={visible}
              onChange={(e) => show(e.target.checked)}
            />
            Hiện mật khẩu
          </label>
          {error && (
            <p role="alert" className="text-sm text-red-700">
              {error}
            </p>
          )}
          <Button type="submit" loading={busy || isLoading} disabled={!!user}>
            Đăng nhập
          </Button>
          <Link
            className="text-center text-sm font-semibold text-ocean hover:underline"
            href="/register-enterprise"
          >
            Đăng ký doanh nghiệp
          </Link>
        </form>
      </Card>
    </main>
  );
}
