"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { UNAUTHORIZED_EVENT, apiClient } from "@/lib/api-client";
import { DEV_MOCK_USERS, isValidUserRole } from "@/lib/role-routes";
import {
  clearAccessToken,
  getAccessToken,
  setAccessToken,
} from "@/lib/token-storage";
import type { AuthResult, AuthUser, LoginRequest } from "@/types/api";

export interface AuthContextValue {
  user: AuthUser | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  isMockMode: boolean;
  login: (credentials: LoginRequest) => Promise<AuthUser>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<AuthUser | null>;
  hasPermission: (permissionCode: string) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function resolveDevMockUser(): AuthUser | null {
  const override = process.env.NEXT_PUBLIC_DEV_ROLE_OVERRIDE?.trim();
  if (isValidUserRole(override)) {
    return DEV_MOCK_USERS[override];
  }
  return null;
}

/**
 * Global authentication provider synchronizing JWT session state with
 * localStorage and optional dev mock role override.
 *
 * @author @Sonsiunhan
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const initialDevMock = resolveDevMockUser();
  const [user, setUser] = useState<AuthUser | null>(initialDevMock);
  const [isLoading, setIsLoading] = useState<boolean>(initialDevMock === null);
  const [isMockMode, setIsMockMode] = useState<boolean>(
    initialDevMock !== null
  );

  const refreshUser = useCallback(async (): Promise<AuthUser | null> => {
    const devMock = resolveDevMockUser();
    if (devMock) {
      setUser(devMock);
      setIsMockMode(true);
      setIsLoading(false);
      return devMock;
    }

    const token = getAccessToken();
    if (!token) {
      setUser(null);
      setIsMockMode(false);
      setIsLoading(false);
      return null;
    }

    try {
      const currentUser = await apiClient.get<AuthUser>("/auth/me");
      setUser(currentUser);
      setIsMockMode(false);
      return currentUser;
    } catch {
      clearAccessToken();
      setUser(null);
      setIsMockMode(false);
      return null;
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (initialDevMock !== null) {
      return;
    }

    let cancelled = false;
    const bootstrapSession = async () => {
      const token = getAccessToken();
      if (!token) {
        if (!cancelled) {
          setUser(null);
          setIsLoading(false);
        }
        return;
      }

      try {
        const currentUser = await apiClient.get<AuthUser>("/auth/me");
        if (!cancelled) {
          setUser(currentUser);
        }
      } catch {
        clearAccessToken();
        if (!cancelled) {
          setUser(null);
        }
      } finally {
        if (!cancelled) {
          setIsLoading(false);
        }
      }
    };

    void bootstrapSession();
    return () => {
      cancelled = true;
    };
  }, [initialDevMock]);

  useEffect(() => {
    const handleUnauthorized = () => {
      setUser(null);
      setIsMockMode(false);
    };
    window.addEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
    return () => {
      window.removeEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
    };
  }, []);

  const login = useCallback(
    async (credentials: LoginRequest): Promise<AuthUser> => {
      const result = await apiClient.post<AuthResult>(
        "/auth/login",
        credentials
      );
      setAccessToken(result.accessToken);
      setUser(result.user);
      setIsMockMode(false);
      return result.user;
    },
    []
  );

  const logout = useCallback(async (): Promise<void> => {
    try {
      if (getAccessToken()) {
        await Promise.race([
          apiClient.post<void>("/auth/logout"),
          new Promise<void>((resolve) => setTimeout(resolve, 1500)),
        ]);
      }
    } catch {
      // Clear local session even if backend is unreachable
    } finally {
      clearAccessToken();
      setUser(null);
      setIsMockMode(false);
    }
  }, []);

  const hasPermission = useCallback(
    (permissionCode: string): boolean => {
      return user?.permissions.includes(permissionCode) ?? false;
    },
    [user]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isLoading,
      isAuthenticated: user !== null,
      isMockMode,
      login,
      logout,
      refreshUser,
      hasPermission,
    }),
    [user, isLoading, isMockMode, login, logout, refreshUser, hasPermission]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return ctx;
}
