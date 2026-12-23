import { useEffect, useRef, type ReactNode } from "react";
import { Button } from "@/components/ui/button";

export function Dialog({
  title,
  busy,
  close,
  children,
}: {
  title: string;
  busy: boolean;
  close: () => void;
  children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current!;
    if (dialog.showModal) dialog.showModal();
    else dialog.open = true;
    return () => dialog.close?.();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-label={title}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
      className="m-auto max-h-[90dvh] w-11/12 max-w-lg space-y-5 overflow-auto rounded-2xl bg-surface p-6 text-foreground shadow-xl backdrop:bg-slate-900/45"
    >
      <div className="flex items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-ocean-dark">{title}</h2>
        <Button size="sm" variant="outline" disabled={busy} onClick={close}>
          Đóng
        </Button>
      </div>
      {children}
    </dialog>
  );
}
