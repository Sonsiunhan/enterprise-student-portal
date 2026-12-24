import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { RoleGuard } from "@/components/auth/role-guard";
import type { AuthContextValue } from "@/contexts/auth-context";
import { DEV_MOCK_USERS } from "@/lib/role-routes";

const replaceMock = vi.fn();
let mockAuthState: AuthContextValue;

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: replaceMock }),
}));

vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => mockAuthState,
}));

function createAuthState(
  overrides: Partial<AuthContextValue>
): AuthContextValue {
  return {
    user: null,
    isLoading: false,
    isAuthenticated: false,
    isMockMode: false,
    login: vi.fn(),
    logout: vi.fn(),
    refreshUser: vi.fn(),
    hasPermission: () => false,
    ...overrides,
  };
}

describe("RoleGuard", () => {
  beforeEach(() => {
    replaceMock.mockReset();
  });

  it("redirects unauthenticated users to /login and provides a direct login button", async () => {
    mockAuthState = createAuthState({ user: null, isLoading: false });

    render(
      <RoleGuard allowedRoles={["ADMIN"]}>
        <div>Admin Content</div>
      </RoleGuard>
    );

    expect(screen.queryByText("Admin Content")).not.toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "Đăng nhập ngay" })
    ).toHaveAttribute("href", "/login");
    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith("/login");
    });
  });

  it("redirects authenticated user with wrong role to their own home route", async () => {
    mockAuthState = createAuthState({
      user: DEV_MOCK_USERS.STUDENT,
      isAuthenticated: true,
      isLoading: false,
    });

    render(
      <RoleGuard allowedRoles={["ADMIN"]}>
        <div>Admin Content</div>
      </RoleGuard>
    );

    expect(screen.queryByText("Admin Content")).not.toBeInTheDocument();
    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith("/student/assignments");
    });
  });

  it("renders protected children when user role is allowed", () => {
    mockAuthState = createAuthState({
      user: DEV_MOCK_USERS.ENTERPRISE,
      isAuthenticated: true,
      isLoading: false,
    });

    render(
      <RoleGuard allowedRoles={["ENTERPRISE"]}>
        <div>Enterprise Workspace</div>
      </RoleGuard>
    );

    expect(screen.getByText("Enterprise Workspace")).toBeInTheDocument();
    expect(replaceMock).not.toHaveBeenCalled();
  });
});
