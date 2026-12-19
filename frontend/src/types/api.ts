/**
 * Shared TypeScript contracts aligned with Backend ApiResponse, PageResponse,
 * and UC01 authentication DTOs (SON-01, SON-04).
 *
 * @author @Sonsiunhan
 */

export type UserRole = "ADMIN" | "ENTERPRISE" | "LECTURER" | "STUDENT";

export type AccountStatus = "PENDING_VERIFICATION" | "ACTIVE" | "LOCKED";

export interface FieldErrorDetail {
  field: string;
  message: string;
}

export interface ApiResponse<T> {
  success: boolean;
  code: string;
  message: string;
  data?: T;
  errors?: FieldErrorDetail[];
  timestamp: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export interface AuthUser {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
  role: UserRole;
  status: AccountStatus;
  permissions: string[];
}

export interface AuthResult {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: AuthUser;
}

export interface LoginRequest {
  email: string;
  password: string;
}
