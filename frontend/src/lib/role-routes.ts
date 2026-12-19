import type { AuthUser, UserRole } from "@/types/api";

export interface RoleNavItem {
  label: string;
  href: string;
}

/**
 * Default landing route for each role matching docs/ui-ux/sitemap-and-layouts.md.
 *
 * @author @Sonsiunhan
 */
export const ROLE_HOME_PATH: Record<UserRole, string> = {
  ADMIN: "/admin/enterprises",
  ENTERPRISE: "/enterprise/requirements",
  LECTURER: "/lecturer/requirements",
  STUDENT: "/student/assignments",
};

export const ROLE_DISPLAY_LABEL: Record<UserRole, string> = {
  ADMIN: "Quản trị viên",
  ENTERPRISE: "Doanh nghiệp",
  LECTURER: "Giảng viên",
  STUDENT: "Sinh viên",
};

/**
 * Floating Top Pill Nav items per role aligned with sitemap-and-layouts.md.
 *
 * @author @Sonsiunhan
 */
export const ROLE_NAV_ITEMS: Record<UserRole, RoleNavItem[]> = {
  ADMIN: [
    { label: "Xác minh DN", href: "/admin/enterprises" },
    { label: "Tài khoản", href: "/admin/accounts" },
    { label: "Phân quyền", href: "/admin/permissions" },
    { label: "Nhật ký", href: "/admin/monitoring" },
    { label: "Đồng bộ đào tạo", href: "/admin/academic-sync" },
  ],
  ENTERPRISE: [
    { label: "Yêu cầu dự án", href: "/enterprise/requirements" },
    { label: "Nghiệm thu", href: "/enterprise/acceptances" },
    { label: "Thảo luận", href: "/discussions" },
  ],
  LECTURER: [
    { label: "Ngân hàng yêu cầu", href: "/lecturer/requirements" },
    { label: "Bài tập lớp", href: "/lecturer/assignments" },
    { label: "Chấm điểm", href: "/lecturer/grading" },
    { label: "Thảo luận", href: "/discussions" },
  ],
  STUDENT: [
    { label: "Bài tập", href: "/student/assignments" },
    { label: "Nhóm của tôi", href: "/student/groups" },
    { label: "Nộp sản phẩm", href: "/student/submissions" },
    { label: "Kết quả", href: "/student/results" },
    { label: "Thảo luận", href: "/discussions" },
  ],
};

/**
 * Development mock users activated only when NEXT_PUBLIC_DEV_ROLE_OVERRIDE is
 * explicitly set in frontend/.env.local so FE teammates can build mock UIs
 * without running the backend.
 *
 * @author @Sonsiunhan
 */
export const DEV_MOCK_USERS: Record<UserRole, AuthUser> = {
  ADMIN: {
    id: 1,
    email: "admin@portal.local",
    fullName: "Quản trị viên Hệ thống",
    phone: "0900000001",
    role: "ADMIN",
    status: "ACTIVE",
    permissions: [
      "PROFILE_MANAGE",
      "USER_MANAGE",
      "ENTERPRISE_VERIFY",
      "RBAC_MANAGE",
      "AUDIT_VIEW",
      "AUDIT_EXPORT",
      "INCIDENT_MANAGE",
      "ACADEMIC_SYNC",
      "DISCUSSION_MODERATE",
    ],
  },
  ENTERPRISE: {
    id: 2,
    email: "enterprise@portal.local",
    fullName: "Đại diện Doanh nghiệp Mẫu",
    phone: "0900000002",
    role: "ENTERPRISE",
    status: "ACTIVE",
    permissions: [
      "PROFILE_MANAGE",
      "REQUIREMENT_MANAGE",
      "ENTERPRISE_ACCEPTANCE",
      "DISCUSSION_PARTICIPATE",
    ],
  },
  LECTURER: {
    id: 3,
    email: "lecturer@portal.local",
    fullName: "TS. Nguyễn Giảng Viên",
    phone: "0900000003",
    role: "LECTURER",
    status: "ACTIVE",
    permissions: [
      "PROFILE_MANAGE",
      "REQUIREMENT_SEARCH",
      "REQUIREMENT_RECEIVE",
      "ASSIGNMENT_MANAGE",
      "ACADEMIC_GRADING",
      "DISCUSSION_PARTICIPATE",
      "DISCUSSION_MODERATE",
    ],
  },
  STUDENT: {
    id: 4,
    email: "student@portal.local",
    fullName: "Nguyễn Sinh Viên",
    phone: "0900000004",
    role: "STUDENT",
    status: "ACTIVE",
    permissions: [
      "PROFILE_MANAGE",
      "GROUP_MANAGE",
      "SUBMISSION_MANAGE",
      "EVALUATION_VIEW",
      "DISCUSSION_PARTICIPATE",
    ],
  },
};

export function isValidUserRole(value: string | undefined): value is UserRole {
  return (
    value === "ADMIN" ||
    value === "ENTERPRISE" ||
    value === "LECTURER" ||
    value === "STUDENT"
  );
}
