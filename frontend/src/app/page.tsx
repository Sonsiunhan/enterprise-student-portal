export default function Home() {
  return (
    <div className="flex flex-1 items-center justify-center bg-zinc-50 px-6 py-16 text-zinc-900 dark:bg-zinc-950 dark:text-zinc-100">
      <main className="w-full max-w-2xl rounded-2xl border border-zinc-200 bg-white p-10 shadow-sm dark:border-zinc-800 dark:bg-zinc-900">
        <p className="text-sm font-medium uppercase tracking-wider text-blue-600 dark:text-blue-400">
          OOAD Project Skeleton
        </p>
        <h1 className="mt-2 text-3xl font-bold tracking-tight">
          Enterprise – Student Portal
        </h1>
        <p className="mt-4 text-base leading-7 text-zinc-600 dark:text-zinc-400">
          Hệ thống quản lý yêu cầu giữa Doanh nghiệp và Sinh viên. Bộ khung
          Frontend (Next.js + TypeScript) đã sẵn sàng cho quá trình phát triển
          tính năng.
        </p>
        <div className="mt-8 grid gap-3 text-sm text-zinc-700 sm:grid-cols-2 dark:text-zinc-300">
          <div className="rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
            <p className="font-semibold">Frontend</p>
            <p className="mt-1 text-zinc-500 dark:text-zinc-400">
              Next.js · TypeScript · Tailwind CSS
            </p>
          </div>
          <div className="rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
            <p className="font-semibold">Backend</p>
            <p className="mt-1 text-zinc-500 dark:text-zinc-400">
              Java 21 · Spring Boot · PostgreSQL · MinIO · Kafka
            </p>
          </div>
        </div>
      </main>
    </div>
  );
}
