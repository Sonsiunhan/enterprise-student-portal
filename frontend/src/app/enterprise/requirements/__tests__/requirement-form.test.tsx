import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiClient } from "@/lib/api-client";
import { RequirementForm } from "../requirement-form";
import type { EnterpriseRequirement } from "../requirements";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
}));

afterEach(() => {
  vi.restoreAllMocks();
  push.mockReset();
});

function changeField(label: string, value: string) {
  fireEvent.change(
    screen.getByLabelText((s) => s.replace("*", "").trim() === label),
    { target: { value } }
  );
}

describe("RequirementForm (MANH-03 / UC09)", () => {
  it("adds, reorders, and submits milestones on create", async () => {
    const postSpy = vi.spyOn(apiClient, "post").mockResolvedValue({
      id: 50,
    });

    render(<RequirementForm mode="create" />);

    changeField("Tiêu đề yêu cầu", "Hệ thống quản lý kho");
    changeField("Lĩnh vực", "Ứng dụng Web");
    changeField("Công nghệ yêu cầu", "Next.js, Spring Boot");
    changeField("Mô tả bài toán", "Xây dựng ứng dụng quản lý nhập xuất kho");
    changeField("Tên mốc 1", "Thiết kế CSDL");
    changeField("Hạn dự kiến mốc 1 (ngày)", "14");

    fireEvent.click(screen.getByRole("button", { name: "+ Thêm mốc" }));
    changeField("Tên mốc 2", "Hoàn thiện MVP");
    changeField("Hạn dự kiến mốc 2 (ngày)", "30");

    // Move milestone 2 up so it becomes orderIndex 1
    fireEvent.click(screen.getAllByRole("button", { name: "Lên" })[1]);

    fireEvent.click(screen.getByRole("button", { name: "Lưu yêu cầu" }));

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith(
        "/enterprise/requirements",
        expect.objectContaining({
          title: "Hệ thống quản lý kho",
          milestones: [
            expect.objectContaining({
              title: "Hoàn thiện MVP",
              orderIndex: 1,
              dueOffsetDays: 30,
            }),
            expect.objectContaining({
              title: "Thiết kế CSDL",
              orderIndex: 2,
              dueOffsetDays: 14,
            }),
          ],
        })
      );
      expect(push).toHaveBeenCalledWith("/enterprise/requirements");
    });
  });

  it("updates an existing requirement in edit mode", async () => {
    const existing: EnterpriseRequirement = {
      id: 7,
      enterpriseId: 10,
      companyName: "ACME",
      title: "Yêu cầu cũ",
      objective: "Mục tiêu cũ",
      description: "Mô tả cũ",
      domainTag: "AI",
      techStack: "Python",
      status: "PUBLISHED",
      registrationDeadline: "2027-02-01T23:59:59Z",
      overallDeadline: "2027-05-01T23:59:59Z",
      hasReceptions: false,
      receptionCount: 0,
      milestones: [
        {
          id: 101,
          title: "Mốc phân tích",
          deliverableDescription: "Báo cáo SRS",
          orderIndex: 1,
          dueOffsetDays: 10,
        },
      ],
      createdAt: "2026-12-20T00:00:00Z",
      updatedAt: "2026-12-20T00:00:00Z",
    };

    const putSpy = vi.spyOn(apiClient, "put").mockResolvedValue(existing);

    render(<RequirementForm mode="edit" initialData={existing} />);

    changeField("Tiêu đề yêu cầu", "Yêu cầu đã cập nhật");
    fireEvent.click(screen.getByRole("button", { name: "Lưu thay đổi" }));

    await waitFor(() => {
      expect(putSpy).toHaveBeenCalledWith(
        "/enterprise/requirements/7",
        expect.objectContaining({
          title: "Yêu cầu đã cập nhật",
          milestones: [
            expect.objectContaining({
              title: "Mốc phân tích",
              orderIndex: 1,
              dueOffsetDays: 10,
            }),
          ],
        })
      );
      expect(push).toHaveBeenCalledWith("/enterprise/requirements");
    });
  });
});
