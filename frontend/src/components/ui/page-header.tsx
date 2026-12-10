import type { ReactNode } from "react";

export interface HeroStat {
  label: string;
  value: string;
}

export function PageHeader({
  title,
  stats,
  actions,
}: {
  title: string;
  stats?: HeroStat[];
  actions?: ReactNode;
}) {
  return (
    <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-ocean-dark via-ocean to-ocean-light px-7 py-6 text-white shadow-[0_14px_34px_rgba(19,73,121,0.18)]">
      {/* Vệt sáng trang trí Aqua Green tạo chiều sâu màu sắc */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -top-16 -right-12 h-52 w-52 rounded-full bg-primary/25 blur-2xl"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -bottom-20 left-1/3 h-44 w-64 rounded-full bg-sky-300/15 blur-2xl"
      />

      <div className="relative flex flex-wrap items-center justify-between gap-4">
        <div className="space-y-3">
          <h1 className="text-2xl font-bold tracking-tight text-white">
            {title}
          </h1>

          {stats && stats.length > 0 && (
            <div className="flex flex-wrap items-center gap-2">
              {stats.map((st) => (
                <span
                  key={st.label}
                  className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/10 px-3 py-1 text-xs font-medium text-sky-100 backdrop-blur-xs"
                >
                  <span className="h-1.5 w-1.5 rounded-full bg-primary" />
                  <strong className="font-semibold text-white">
                    {st.value}
                  </strong>
                  {st.label}
                </span>
              ))}
            </div>
          )}
        </div>

        {actions && (
          <div className="flex flex-wrap items-center gap-2.5">{actions}</div>
        )}
      </div>
    </section>
  );
}
