import { useState } from "react";
import { Button } from "@/components/ui/button";
import { dateLabel, message, type Submission } from "./model";
import { download } from "./storage";
export function History({ items }: { items: Submission[] }) {
  const [busy, setBusy] = useState<number>();
  const [error, setError] = useState("");
  async function getFile(id: number) {
    if (busy) return;
    setBusy(id);
    setError("");
    try {
      await download(id);
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(undefined);
    }
  }
  return (
    <div className="space-y-3 border-t border-border pt-4">
      <h3 className="font-semibold">Lịch sử bài nộp ({items.length})</h3>
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      {!items.length ? (
        <p className="text-muted">Chưa có phiên bản nào.</p>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-border">
          <table className="w-full text-left text-sm">
            <thead className="bg-surface-muted text-ocean">
              <tr>
                {[
                  "Phiên bản",
                  "Tệp sản phẩm",
                  "Người nộp",
                  "Thời điểm",
                  "Ghi chú",
                  "Tải xuống",
                ].map((label) => (
                  <th key={label} className="p-3">
                    {label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {items.map((s) => (
                <tr key={s.id} className="border-t border-border">
                  <th className="p-3">v{s.versionNumber}</th>
                  <td className="min-w-40 p-3 wrap-anywhere">
                    {s.originalFilename}
                    <p className="text-xs text-muted">
                      {s.sizeBytes.toLocaleString("vi-VN")} byte
                    </p>
                  </td>
                  <td className="p-3">{s.submittedByName}</td>
                  <td className="p-3">{dateLabel(s.submittedAt)}</td>
                  <td className="min-w-32 p-3 whitespace-pre-wrap wrap-anywhere">
                    {s.note || "—"}
                  </td>
                  <td className="p-3">
                    <Button
                      size="sm"
                      variant="outline"
                      loading={busy === s.fileId}
                      disabled={!!busy}
                      onClick={() => getFile(s.fileId)}
                    >
                      Tải tệp
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
