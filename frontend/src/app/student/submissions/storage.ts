import { apiClient } from "@/lib/api-client";
import { failure } from "./model";

const mimeTypes = new Map([
  ["pdf", ["application/pdf"]],
  [
    "zip",
    [
      "application/zip",
      "application/x-zip-compressed",
      "application/octet-stream",
    ],
  ],
  [
    "docx",
    [
      "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      "application/zip",
      "application/octet-stream",
    ],
  ],
]);
function types(file: File) {
  const name = file.name.trim();
  const index = name.lastIndexOf(".");
  return index > 0
    ? mimeTypes.get(name.slice(index + 1).toLowerCase())
    : undefined;
}
export function fileError(file?: File) {
  if (!file) return "Chọn tệp sản phẩm.";
  if (!file.size) return "Tệp không được rỗng.";
  if (file.size > 50 * 1024 * 1024) return "Tệp không được vượt quá 50 MiB.";
  const allowed = types(file);
  if (!allowed) return "Chỉ chấp nhận PDF, ZIP hoặc DOCX.";
  const mime = file.type.split(";")[0].trim().toLowerCase();
  if (mime && !allowed.includes(mime))
    return "Kiểu nội dung không khớp với phần mở rộng của tệp.";
  return "";
}
function signedUrl(url: string) {
  if (!url || !/^https?:\/\//i.test(url))
    throw failure("Liên kết tệp không hợp lệ.");
  return url;
}
interface Ticket {
  uploadUrl: string;
  objectKey: string;
  contentType: string;
}
export async function upload(file: File, stage: (value: string) => void) {
  const error = fileError(file);
  if (error) throw failure(error);
  if (!crypto.subtle)
    throw failure("Cần HTTPS hoặc localhost để xác minh tệp.");
  const originalFilename = file.name;
  const purpose = "SUBMISSION";
  stage("Đang lấy liên kết tải lên…");
  const ticket = await apiClient.post<Ticket>("/files/presign-upload", {
    originalFilename,
    contentType: file.type || types(file)?.[0],
    sizeBytes: file.size,
    purpose,
  });
  const { contentType, objectKey } = ticket;
  if (!contentType || !objectKey) throw failure("Thiếu thông tin tải tệp.");
  stage("Đang tải tệp lên…");
  const response = await fetch(signedUrl(ticket.uploadUrl), {
    method: "PUT",
    credentials: "omit",
    headers: { "Content-Type": contentType },
    body: file,
  });
  if (!response.ok)
    throw failure(
      "Tải tệp lên không thành công (HTTP " + response.status + ")."
    );
  stage("Đang tính SHA-256…");
  const hash = await crypto.subtle.digest("SHA-256", await file.arrayBuffer());
  const sha256Hash = Array.from(new Uint8Array(hash), (b) =>
    b.toString(16).padStart(2, "0")
  ).join("");
  stage("Đang xác nhận tệp…");
  const metadata = await apiClient.post<{ id: number }>(
    "/files/confirm-upload",
    { objectKey, originalFilename, contentType, sha256Hash, purpose }
  );
  if (!Number.isSafeInteger(metadata?.id) || metadata.id <= 0)
    throw failure("Máy chủ chưa xác nhận mã tệp.");
  return metadata.id;
}
export async function download(fileId: number) {
  const ticket = await apiClient.get<{
    downloadUrl: string;
    originalFilename: string;
  }>("/files/" + fileId + "/download-url");
  const link = document.createElement("a");
  link.href = signedUrl(ticket.downloadUrl);
  link.download = ticket.originalFilename;
  link.rel = "noreferrer";
  document.body.appendChild(link);
  link.click();
  link.remove();
}
