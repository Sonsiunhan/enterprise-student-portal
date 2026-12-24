import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { DashboardShell } from "@/components/layout/dashboard-shell";

vi.mock("next/navigation", () => ({
  usePathname: () => "/enterprise/requirements",
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
}));

describe("DashboardShell", () => {
  it("renders role navigation links, active state, user chip, and logout trigger", () => {
    const onLogout = vi.fn();

    render(
      <DashboardShell
        role="ENTERPRISE"
        userName="Công ty Mẫu"
        onLogout={onLogout}
      >
        <div>Workspace Body</div>
      </DashboardShell>
    );

    expect(screen.getByText("Workspace Body")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Yêu cầu dự án" })).toHaveAttribute(
      "href",
      "/enterprise/requirements"
    );
    expect(screen.getByRole("link", { name: "Nghiệm thu" })).toHaveAttribute(
      "href",
      "/enterprise/acceptances"
    );
    expect(screen.getByRole("link", { name: "Thảo luận" })).toHaveAttribute(
      "href",
      "/discussions"
    );
    expect(screen.getByText("Công ty Mẫu")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Menu tài khoản" }));
    expect(
      screen.getByRole("menuitem", { name: "Hồ sơ cá nhân" })
    ).toHaveAttribute("href", "/profile");
    expect(
      screen.getByRole("menuitem", { name: "Đổi mật khẩu" })
    ).toHaveAttribute("href", "/profile?tab=password");

    fireEvent.click(screen.getByRole("menuitem", { name: "Đăng xuất" }));
    expect(onLogout).toHaveBeenCalledTimes(1);
  });
});
