import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  ApiClientError,
  UNAUTHORIZED_EVENT,
  apiClient,
} from "@/lib/api-client";
import {
  clearAccessToken,
  getAccessToken,
  setAccessToken,
} from "@/lib/token-storage";

describe("apiClient", () => {
  beforeEach(() => {
    clearAccessToken();
    vi.restoreAllMocks();
  });

  afterEach(() => {
    clearAccessToken();
  });

  it("attaches Bearer token from localStorage and unwraps ApiResponse data", async () => {
    setAccessToken("jwt-token-123");
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        success: true,
        code: "OK",
        message: "Thành công",
        data: { status: "UP" },
        timestamp: "2026-12-19T10:00:00Z",
      }),
    });
    vi.stubGlobal("fetch", fetchMock);

    const data = await apiClient.get<{ status: string }>("/health");

    expect(data).toEqual({ status: "UP" });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/v1/health",
      expect.objectContaining({
        method: "GET",
        headers: expect.objectContaining({
          Authorization: "Bearer jwt-token-123",
        }),
      })
    );
  });

  it("throws ApiClientError with fieldErrors on 400 validation failure", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue({
        ok: false,
        status: 400,
        json: async () => ({
          success: false,
          code: "VALIDATION_ERROR",
          message: "Dữ liệu đầu vào chưa hợp lệ",
          errors: [{ field: "email", message: "Email không đúng định dạng" }],
          timestamp: "2026-12-19T10:00:00Z",
        }),
      })
    );

    await expect(
      apiClient.post("/auth/login", { email: "bad", password: "" })
    ).rejects.toMatchObject({
      name: "ApiClientError",
      status: 400,
      code: "VALIDATION_ERROR",
    });

    try {
      await apiClient.post("/auth/login", { email: "bad", password: "" });
    } catch (error) {
      expect(error).toBeInstanceOf(ApiClientError);
      expect((error as ApiClientError).getFieldError("email")).toBe(
        "Email không đúng định dạng"
      );
    }
  });

  it("clears stored token and dispatches unauthorized event on 401", async () => {
    setAccessToken("expired-jwt");
    const listener = vi.fn();
    window.addEventListener(UNAUTHORIZED_EVENT, listener);

    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue({
        ok: false,
        status: 401,
        json: async () => ({
          success: false,
          code: "UNAUTHORIZED",
          message: "Vui lòng đăng nhập để tiếp tục",
          timestamp: "2026-12-19T10:00:00Z",
        }),
      })
    );

    await expect(apiClient.get("/auth/me")).rejects.toBeInstanceOf(
      ApiClientError
    );
    expect(getAccessToken()).toBeNull();
    expect(listener).toHaveBeenCalledTimes(1);

    window.removeEventListener(UNAUTHORIZED_EVENT, listener);
  });
});
