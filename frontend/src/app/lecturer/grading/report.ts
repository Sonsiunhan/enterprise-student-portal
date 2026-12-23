import { ApiClientError, UNAUTHORIZED_EVENT } from "@/lib/api-client";
import { getAccessToken, clearAccessToken } from "@/lib/token-storage";
import type { Milestone } from "./model";

// The export controller returns bytes, not the JSON envelope read by apiClient.
export async function report(id: number, format: "CSV" | "XLSX") {
  const base = (
    process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api/v1"
  ).replace(/\/+$/, "");
  const token = getAccessToken();
  const response = await fetch(
    base + "/lecturer/assignments/" + id + "/grades/export?format=" + format,
    {
      headers: token ? { Authorization: "Bearer " + token } : {},
      cache: "no-store",
    }
  );
  if (response.status === 401) {
    clearAccessToken();
    window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
  }
  if (!response.ok) {
    const error = await response.json().catch(() => null);
    throw new ApiClientError(
      response.status,
      "EXPORT",
      error?.message || "Không thể tải bảng điểm."
    );
  }
  return response;
}
export function download(url: string, name: string) {
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.rel = "noopener noreferrer";
  document.body.appendChild(link);
  link.click();
  link.remove();
}
export async function exportGrades(id: number, format: "CSV" | "XLSX") {
  const res = await report(id, format);
  const url = URL.createObjectURL(await res.blob());
  try {
    download(url, "bang-diem-" + id + "." + format.toLowerCase());
  } finally {
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}

// ProjectEvaluationService quotes cells containing commas, quotes or line breaks.
function csvRows(text: string) {
  const rows: string[][] = [];
  let row: string[] = [],
    cell = "",
    quoted = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (c === '"') {
      if (quoted && text[i + 1] === '"') {
        cell += c;
        i++;
      } else quoted = !quoted;
    } else if (!quoted && c === ",") {
      row.push(cell);
      cell = "";
    } else if (!quoted && c === "\n") {
      rows.push([...row, cell]);
      row = [];
      cell = "";
    } else if (quoted || c !== "\r") cell += c;
  }
  if (row.length || cell) rows.push([...row, cell]);
  return rows;
}
export function acceptanceByGroup(text: string, m: Milestone) {
  const [headers, ...rows] = csvRows(text.replace(/^\uFEFF/, ""));
  const index = headers?.indexOf(
    "M" + m.orderIndex + " (" + m.title + ") - Enterprise Acceptance"
  );
  if (headers?.[0] !== "Group ID" || index < 0)
    throw new ApiClientError(
      0,
      "CSV",
      "Không tìm thấy cột nghiệm thu của mốc."
    );
  const labels = new Map([
    ["APPROVED", "Đạt nghiệm thu"],
    ["NEEDS_REVISION", "Cần chỉnh sửa"],
    ["REJECTED", "Từ chối"],
    ["N/A", "Chưa có kết quả"],
  ]);
  return new Map(
    rows.map((row) => [
      Number(row[0]),
      labels.get(row[index]) ?? "Không xác định",
    ])
  );
}
