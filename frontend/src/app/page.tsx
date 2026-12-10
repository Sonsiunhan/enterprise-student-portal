import Link from "next/link";

export default function Home() {
  return (
    <div className="flex flex-1 items-center justify-center px-6 py-16 text-foreground">
      <main className="w-full max-w-2xl rounded-3xl border border-white/80 bg-surface p-10 shadow-[0_16px_40px_rgba(19,73,121,0.08)]">
        <span className="inline-flex items-center gap-1.5 rounded-full bg-primary-soft px-3 py-1 text-xs font-bold tracking-wider text-primary-soft-foreground uppercase">
          <span className="h-1.5 w-1.5 rounded-full bg-primary" />
          OOAD Project Skeleton
        </span>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-ocean-dark">
          Enterprise – Student Portal
        </h1>
        <p className="mt-3 text-base leading-7 text-muted">
          Hệ thống quản lý yêu cầu giữa Doanh nghiệp và Sinh viên.
        </p>

        <div className="mt-7 grid gap-3 text-sm sm:grid-cols-2">
          <div className="rounded-2xl border border-border bg-surface-muted p-4">
            <p className="font-semibold text-ocean-dark">Frontend</p>
            <p className="mt-1 text-muted">
              Next.js · TypeScript · Tailwind CSS
            </p>
          </div>
          <div className="rounded-2xl border border-border bg-surface-muted p-4">
            <p className="font-semibold text-ocean-dark">Backend</p>
            <p className="mt-1 text-muted">
              Java 21 · Spring Boot · PostgreSQL · MinIO · Kafka
            </p>
          </div>
        </div>

        <div className="mt-8 flex flex-wrap items-center gap-3">
          <Link
            href="/ui-preview"
            className="inline-flex h-10 items-center justify-center rounded-full bg-primary px-5 text-sm font-semibold text-primary-foreground shadow-[0_6px_18px_rgba(47,211,160,0.36)] transition-all hover:bg-primary-hover"
          >
            Xem Trang Mẫu UI/UX →
          </Link>
        </div>
      </main>
    </div>
  );
}
