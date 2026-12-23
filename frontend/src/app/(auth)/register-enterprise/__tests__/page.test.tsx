import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiClientError, apiClient } from "@/lib/api-client";
import Page from "../page";
import { MAX_PROOF_FILE_SIZE_BYTES, validateProofFile } from "../upload-proof";

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

function changeField(label: string, value: string) {
  fireEvent.change(
    screen.getByLabelText((s) => s.replace("*", "").trim() === label),
    { target: { value } }
  );
}

function createMockFile(name: string, type: string, size = 1024): File {
  const file = new File(["%PDF-1.4 content"], name, { type });
  Object.defineProperty(file, "size", { value: size });
  file.arrayBuffer = vi
    .fn()
    .mockResolvedValue(new Uint8Array([1, 2, 3]).buffer);
  return file;
}

describe("RegisterEnterprisePage (MANH-01 / UC02)", () => {
  it("validates file format and 50 MB size limit", () => {
    const exeFile = createMockFile("malware.exe", "application/x-msdownload");
    expect(validateProofFile(exeFile)).toContain("PDF, JPG hoặc PNG");

    const hugePdf = createMockFile(
      "huge.pdf",
      "application/pdf",
      MAX_PROOF_FILE_SIZE_BYTES + 1
    );
    expect(validateProofFile(hugePdf)).toContain("50 MB");

    const validPdf = createMockFile("giay-phep.pdf", "application/pdf", 2048);
    expect(validateProofFile(validPdf)).toBeUndefined();
  });

  it("shows validation errors when submitting empty form", async () => {
    render(<Page />);
    fireEvent.click(screen.getByRole("button", { name: "Gửi đăng ký" }));

    expect(
      await screen.findByText("Vui lòng nhập tên doanh nghiệp.")
    ).toBeInTheDocument();
    expect(screen.getByText("Vui lòng nhập mã số thuế.")).toBeInTheDocument();
    expect(
      screen.getByText("Vui lòng chọn tệp minh chứng pháp lý (PDF, JPG, PNG).")
    ).toBeInTheDocument();
  });

  it("uploads proof file via presigned URL and registers enterprise", async () => {
    const digestSpy = vi
      .spyOn(crypto.subtle, "digest")
      .mockResolvedValue(new Uint8Array(32).fill(0xab).buffer);

    const fetchMock = vi
      .fn()
      .mockResolvedValue(new Response(null, { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);

    const postSpy = vi
      .spyOn(apiClient, "post")
      .mockResolvedValueOnce({
        uploadUrl: "http://minio.local/presigned-put",
        objectKey: "enterprise-proof/uuid.pdf",
        bucket: "portal",
        sanitizedFilename: "giay-phep.pdf",
        contentType: "application/pdf",
        expiresInSeconds: 300,
      })
      .mockResolvedValueOnce({
        id: 99,
        originalFilename: "giay-phep.pdf",
        contentType: "application/pdf",
        sizeBytes: 2048,
        sha256Hash: "ab".repeat(32),
        filePurpose: "ENTERPRISE_PROOF",
        createdAt: "2026-12-23T12:00:00Z",
      })
      .mockResolvedValueOnce({
        userId: 10,
        email: "hr@acme.vn",
        fullName: "Trần Thị B",
        phone: "0912345678",
        companyName: "Công ty TNHH ACME",
        taxCode: "0101234567",
        representativeName: "Nguyễn Văn A",
        website: "https://acme.vn",
        description: "Công ty phần mềm",
        verificationStatus: "PENDING_VERIFICATION",
        proofFileId: 99,
        proofFileName: "giay-phep.pdf",
      });

    render(<Page />);

    changeField("Tên doanh nghiệp", "Công ty TNHH ACME");
    changeField("Mã số thuế", "0101234567");
    changeField("Người đại diện", "Nguyễn Văn A");
    changeField("Người phụ trách", "Trần Thị B");
    changeField("Email liên hệ", "hr@acme.vn");
    changeField("Số điện thoại", "0912345678");
    changeField("Mật khẩu", "Secret123!");
    changeField("Xác nhận mật khẩu", "Secret123!");
    changeField("Website", "https://acme.vn");
    changeField("Mô tả doanh nghiệp", "Công ty phần mềm");

    const fileInput = screen.getByLabelText(/Tệp minh chứng pháp lý/i);
    const pdfFile = createMockFile("giay-phep.pdf", "application/pdf", 2048);
    fireEvent.change(fileInput, { target: { files: [pdfFile] } });

    fireEvent.click(screen.getByRole("button", { name: "Gửi đăng ký" }));

    expect(
      await screen.findByText("Đăng ký doanh nghiệp thành công")
    ).toBeInTheDocument();
    expect(screen.getAllByText("Chờ xác minh").length).toBeGreaterThanOrEqual(
      1
    );
    expect(digestSpy).toHaveBeenCalledOnce();
    expect(fetchMock).toHaveBeenCalledWith(
      "http://minio.local/presigned-put",
      expect.objectContaining({ method: "PUT" })
    );
    expect(postSpy).toHaveBeenNthCalledWith(
      3,
      "/enterprises/register",
      expect.objectContaining({
        companyName: "Công ty TNHH ACME",
        taxCode: "0101234567",
        email: "hr@acme.vn",
        proofFileId: 99,
      })
    );
  });

  it("displays backend error alert when registration fails", async () => {
    vi.spyOn(crypto.subtle, "digest").mockResolvedValue(
      new Uint8Array(32).fill(0xcd).buffer
    );
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(new Response(null, { status: 200 }))
    );
    vi.spyOn(apiClient, "post")
      .mockResolvedValueOnce({
        uploadUrl: "http://minio.local/put",
        objectKey: "k",
        bucket: "portal",
        sanitizedFilename: "doc.pdf",
        contentType: "application/pdf",
        expiresInSeconds: 300,
      })
      .mockResolvedValueOnce({
        id: 12,
        originalFilename: "doc.pdf",
        contentType: "application/pdf",
        sizeBytes: 1024,
        sha256Hash: "cd".repeat(32),
        filePurpose: "ENTERPRISE_PROOF",
        createdAt: "2026-12-23T12:00:00Z",
      })
      .mockRejectedValueOnce(
        new ApiClientError(409, "CONFLICT", "Mã số thuế đã tồn tại.")
      );

    render(<Page />);

    changeField("Tên doanh nghiệp", "ACME");
    changeField("Mã số thuế", "0101234567");
    changeField("Người đại diện", "Nguyễn Văn A");
    changeField("Người phụ trách", "Trần Thị B");
    changeField("Email liên hệ", "hr@acme.vn");
    changeField("Mật khẩu", "Secret123!");
    changeField("Xác nhận mật khẩu", "Secret123!");
    fireEvent.change(screen.getByLabelText(/Tệp minh chứng pháp lý/i), {
      target: { files: [createMockFile("doc.pdf", "application/pdf")] },
    });

    fireEvent.click(screen.getByRole("button", { name: "Gửi đăng ký" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "Mã số thuế đã tồn tại."
      );
    });
  });
});
