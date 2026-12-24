import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { AuthContextValue } from "@/contexts/auth-context";
import { DEV_MOCK_USERS } from "@/lib/role-routes";
import Home from "../page";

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

describe("Home page", () => {
  beforeEach(() => {
    replaceMock.mockReset();
  });

  it("redirects unauthenticated visitors to /login", async () => {
    mockAuthState = createAuthState({ user: null, isLoading: false });

    render(<Home />);

    expect(screen.getByRole("status")).toBeInTheDocument();
    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith("/login");
    });
  });

  it("redirects authenticated users to their role home route", async () => {
    mockAuthState = createAuthState({
      user: DEV_MOCK_USERS.ENTERPRISE,
      isAuthenticated: true,
      isLoading: false,
    });

    render(<Home />);

    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith("/enterprise/requirements");
    });
  });

  it("waits without redirecting while auth session is still loading", () => {
    mockAuthState = createAuthState({ user: null, isLoading: true });

    render(<Home />);

    expect(screen.getByRole("status")).toBeInTheDocument();
    expect(replaceMock).not.toHaveBeenCalled();
  });
});
