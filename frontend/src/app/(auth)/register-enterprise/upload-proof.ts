import { apiClient } from "@/lib/api-client";

export const MAX_PROOF_FILE_SIZE_BYTES = 50 * 1024 * 1024; // 50 MB

const ALLOWED_EXTENSIONS = [".pdf", ".jpg", ".jpeg", ".png"] as const;
const ALLOWED_MIME_TYPES = new Set([
  "application/pdf",
  "image/jpeg",
  "image/png",
]);

export interface PresignedUploadTicket {
  uploadUrl: string;
  objectKey: string;
  bucket: string;
  sanitizedFilename: string;
  contentType: string;
  expiresInSeconds: number;
}

export interface FileMetadataResponse {
  id: number;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  sha256Hash: string;
  filePurpose: string;
  createdAt: string;
}

export function validateProofFile(file: File | null): string | undefined {
  if (!file) {
    return "Vui lòng chọn tệp minh chứng pháp lý (PDF, JPG, PNG).";
  }

  const lowerName = file.name.toLowerCase();
  const hasValidExt = ALLOWED_EXTENSIONS.some((ext) => lowerName.endsWith(ext));
  const hasValidMime = !file.type || ALLOWED_MIME_TYPES.has(file.type);

  if (!hasValidExt || !hasValidMime) {
    return "Chỉ hỗ trợ định dạng PDF, JPG hoặc PNG.";
  }

  if (file.size <= 0) {
    return "Tệp minh chứng rỗng, vui lòng chọn tệp hợp lệ.";
  }

  if (file.size > MAX_PROOF_FILE_SIZE_BYTES) {
    return "Dung lượng tệp vượt quá giới hạn tối đa 50 MB.";
  }

  return undefined;
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function resolveContentType(file: File): string {
  if (file.type && ALLOWED_MIME_TYPES.has(file.type)) {
    return file.type;
  }
  const lower = file.name.toLowerCase();
  if (lower.endsWith(".pdf")) return "application/pdf";
  if (lower.endsWith(".png")) return "image/png";
  return "image/jpeg";
}

export async function computeFileSha256(file: File): Promise<string> {
  const buffer = await file.arrayBuffer();
  const hashBuffer = await crypto.subtle.digest("SHA-256", buffer);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

/**
 * Uploads an enterprise legal proof file directly to MinIO via presigned URL
 * and confirms its metadata with the backend (SON-06, UC02).
 */
export async function uploadEnterpriseProof(
  file: File
): Promise<FileMetadataResponse> {
  const contentType = resolveContentType(file);
  const sha256Hash = await computeFileSha256(file);

  const ticket = await apiClient.post<PresignedUploadTicket>(
    "/files/presign-upload",
    {
      originalFilename: file.name,
      contentType,
      sizeBytes: file.size,
      purpose: "ENTERPRISE_PROOF",
    }
  );

  let putResponse: Response;
  try {
    putResponse = await fetch(ticket.uploadUrl, {
      method: "PUT",
      headers: {
        "Content-Type": ticket.contentType || contentType,
      },
      body: file,
    });
  } catch {
    throw new Error("Tải tệp minh chứng lên máy chủ lưu trữ thất bại.");
  }

  if (!putResponse.ok) {
    throw new Error("Không thể tải tệp minh chứng lên. Vui lòng thử lại.");
  }

  return apiClient.post<FileMetadataResponse>("/files/confirm-upload", {
    objectKey: ticket.objectKey,
    originalFilename: file.name,
    contentType: ticket.contentType || contentType,
    sha256Hash,
    purpose: "ENTERPRISE_PROOF",
  });
}
