import { fireEvent, render, screen } from "@testing-library/react";
import { it, expect, vi, afterEach } from "vitest";
import Page from "../page";
import { apiClient } from "@/lib/api-client";
vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    hasPermission: () => true,
    user: { id: 1 },
    refreshUser: vi.fn(),
  }),
}));
afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});
function click(name: string) {
  fireEvent.click(screen.getByRole("button", { name }));
}
function change(label: string, value: string) {
  fireEvent.change(
    screen.getByLabelText((s) => s.replace("*", "").trim() === label),
    { target: { value } }
  );
}
it("syncs the selected semester and reports created and updated counts", async () => {
  vi.spyOn(apiClient, "get").mockImplementation(async (path) =>
    path.endsWith("semesters") ? ["2026-1", "2026-2"] : []
  );
  const sync = vi.spyOn(apiClient, "post").mockResolvedValue({
    semester: "2026-2",
    classesCreated: 3,
    classesUpdated: 2,
    studentsCreated: 20,
    studentsUpdated: 0,
    lecturersCreated: 1,
    lecturersUpdated: 0,
  });
  render(<Page />);
  await screen.findByText("2026-2");
  change("Học kỳ", "2026-2");
  click("Đồng bộ dữ liệu đào tạo");
  expect(await screen.findByText(/3 thêm mới/)).toHaveTextContent("2 cập nhật");
  expect(sync).toHaveBeenCalledWith("/admin/academic-sync?semester=2026-2");
});
