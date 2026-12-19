-- =============================================================================
-- V3: Development Seed Data (SON-03)
--   - 4 standard RBAC roles: ADMIN, ENTERPRISE, LECTURER, STUDENT
--   - 19 baseline permissions mapped to roles across UC01-UC19
--   - 4 dev accounts (password for all dev accounts: Portal@123)
-- =============================================================================

INSERT INTO roles (code, name, description, created_at, updated_at) VALUES
    ('ADMIN', 'Quản trị viên', 'Quản trị hệ thống, xác minh doanh nghiệp, phân quyền, giám sát và đồng bộ đào tạo', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ENTERPRISE', 'Doanh nghiệp', 'Đăng tải yêu cầu dự án, theo dõi và nghiệm thu sản phẩm sinh viên', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('LECTURER', 'Giảng viên', 'Tìm kiếm, tiếp nhận yêu cầu, giao bài tập lớp học phần và chấm điểm học thuật', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('STUDENT', 'Sinh viên', 'Lập nhóm thực hiện dự án, cập nhật tiến độ, nộp sản phẩm và xem kết quả đánh giá', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO permissions (code, name, module, description, created_at, updated_at) VALUES
    ('PROFILE_MANAGE', 'Quản lý hồ sơ cá nhân', 'ACCOUNT', 'Xem/cập nhật hồ sơ cá nhân và đổi mật khẩu (UC03)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('USER_MANAGE', 'Quản lý tài khoản người dùng', 'ACCOUNT', 'Tìm kiếm, chỉnh sửa và khóa/mở khóa tài khoản (UC05)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ENTERPRISE_VERIFY', 'Xác minh doanh nghiệp', 'ACCOUNT', 'Phê duyệt, yêu cầu bổ sung hoặc từ chối hồ sơ doanh nghiệp (UC04)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('RBAC_MANAGE', 'Quản lý phân quyền RBAC', 'ACCOUNT', 'Cấu hình ma trận quyền theo vai trò (UC06)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('AUDIT_VIEW', 'Xem nhật ký hoạt động', 'MONITORING', 'Giám sát nhật ký hoạt động hệ thống (UC07)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('AUDIT_EXPORT', 'Xuất báo cáo nhật ký', 'MONITORING', 'Kết xuất báo cáo nhật ký CSV/XLSX (UC08)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('INCIDENT_MANAGE', 'Quản lý sự cố hệ thống', 'MONITORING', 'Ghi nhận và cập nhật trạng thái sự cố (UC07)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ACADEMIC_SYNC', 'Đồng bộ dữ liệu đào tạo', 'MONITORING', 'Kích hoạt đồng bộ dữ liệu học kỳ/lớp/sinh viên (UC19)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('REQUIREMENT_MANAGE', 'Quản lý yêu cầu dự án', 'REQUIREMENT', 'Tạo, sửa, đóng, xóa yêu cầu và mốc dự án gốc (UC09)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('REQUIREMENT_SEARCH', 'Tìm kiếm yêu cầu công khai', 'REQUIREMENT', 'Tra cứu yêu cầu đang công khai của doanh nghiệp (UC11)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('REQUIREMENT_RECEIVE', 'Tiếp nhận yêu cầu', 'REQUIREMENT', 'Tiếp nhận hoặc hủy tiếp nhận yêu cầu dự án (UC12)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ASSIGNMENT_MANAGE', 'Quản lý bài tập lớp học phần', 'DELIVERY', 'Giao, cập nhật, hủy bài tập và gia hạn mốc lớp (UC13, UC14)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('GROUP_MANAGE', 'Lập và quản lý nhóm sinh viên', 'DELIVERY', 'Tạo nhóm, mời thành viên, phản hồi, chuyển trưởng nhóm, rời/giải tán nhóm (UC16)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('SUBMISSION_MANAGE', 'Cập nhật tiến độ và nộp sản phẩm', 'DELIVERY', 'Cập nhật phần trăm tiến độ và nộp phiên bản sản phẩm theo mốc (UC17)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('DISCUSSION_PARTICIPATE', 'Tham gia thảo luận', 'DELIVERY', 'Gửi và xem bình luận trên các kênh thảo luận được phép (UC15)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('DISCUSSION_MODERATE', 'Kiểm duyệt thảo luận', 'DELIVERY', 'Ẩn/xóa mềm bình luận vi phạm trên kênh thảo luận (UC15)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ENTERPRISE_ACCEPTANCE', 'Nghiệm thu sản phẩm theo mốc', 'EVALUATION', 'Xem bài nộp, góp ý thực tiễn và đánh giá nghiệm thu (UC10)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ACADEMIC_GRADING', 'Chấm và công bố điểm học thuật', 'EVALUATION', 'Chấm điểm, công bố điểm và xuất bảng điểm CSV/XLSX (UC14)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('EVALUATION_VIEW', 'Xem kết quả đánh giá tổng hợp', 'EVALUATION', 'Xem điểm học thuật đã công bố và kết quả nghiệm thu doanh nghiệp (UC18)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Map ADMIN permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN ('PROFILE_MANAGE', 'USER_MANAGE', 'ENTERPRISE_VERIFY', 'RBAC_MANAGE',
                 'AUDIT_VIEW', 'AUDIT_EXPORT', 'INCIDENT_MANAGE', 'ACADEMIC_SYNC', 'DISCUSSION_MODERATE');

-- Map ENTERPRISE permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ENTERPRISE'
  AND p.code IN ('PROFILE_MANAGE', 'REQUIREMENT_MANAGE', 'ENTERPRISE_ACCEPTANCE', 'DISCUSSION_PARTICIPATE');

-- Map LECTURER permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'LECTURER'
  AND p.code IN ('PROFILE_MANAGE', 'REQUIREMENT_SEARCH', 'REQUIREMENT_RECEIVE', 'ASSIGNMENT_MANAGE',
                 'ACADEMIC_GRADING', 'DISCUSSION_PARTICIPATE', 'DISCUSSION_MODERATE');

-- Map STUDENT permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'STUDENT'
  AND p.code IN ('PROFILE_MANAGE', 'GROUP_MANAGE', 'SUBMISSION_MANAGE', 'EVALUATION_VIEW', 'DISCUSSION_PARTICIPATE');

-- Seed 4 dev accounts (BCrypt hash of 'Portal@123' for local development only)
INSERT INTO users (email, password_hash, full_name, phone, status, failed_login_attempts, role_id, created_at, updated_at)
SELECT 'admin@portal.local', '$2a$10$xCCcOsOk0SqJt9sEI/4lQelxj.94LJj0y6yzyZMR/F4nhhXKDYyBC', 'Quản trị viên Hệ thống', '0900000001', 'ACTIVE', 0, r.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles r WHERE r.code = 'ADMIN';

INSERT INTO users (email, password_hash, full_name, phone, status, failed_login_attempts, role_id, created_at, updated_at)
SELECT 'enterprise@portal.local', '$2a$10$xCCcOsOk0SqJt9sEI/4lQelxj.94LJj0y6yzyZMR/F4nhhXKDYyBC', 'Đại diện Doanh nghiệp Mẫu', '0900000002', 'ACTIVE', 0, r.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles r WHERE r.code = 'ENTERPRISE';

INSERT INTO users (email, password_hash, full_name, phone, status, failed_login_attempts, role_id, created_at, updated_at)
SELECT 'lecturer@portal.local', '$2a$10$xCCcOsOk0SqJt9sEI/4lQelxj.94LJj0y6yzyZMR/F4nhhXKDYyBC', 'TS. Nguyễn Giảng Viên', '0900000003', 'ACTIVE', 0, r.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles r WHERE r.code = 'LECTURER';

INSERT INTO users (email, password_hash, full_name, phone, status, failed_login_attempts, role_id, created_at, updated_at)
SELECT 'student@portal.local', '$2a$10$xCCcOsOk0SqJt9sEI/4lQelxj.94LJj0y6yzyZMR/F4nhhXKDYyBC', 'Nguyễn Sinh Viên', '0900000004', 'ACTIVE', 0, r.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles r WHERE r.code = 'STUDENT';

-- Seed corresponding role profiles
INSERT INTO administrators (user_id, admin_code, department, created_at, updated_at)
SELECT u.id, 'ADM001', 'Trung tâm Công nghệ Thông tin', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM users u WHERE u.email = 'admin@portal.local';

INSERT INTO enterprises (user_id, company_name, tax_code, representative_name, website, description, verification_status, verified_by, verified_at, created_at, updated_at)
SELECT u.id, 'Công ty Cổ phần Giải pháp Phần mềm Mẫu', '0100000001', 'Trần Đại Diện', 'https://enterprise.portal.local', 'Doanh nghiệp đối tác mẫu phục vụ kiểm thử phát triển', 'VERIFIED', a.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM users u, users a
WHERE u.email = 'enterprise@portal.local' AND a.email = 'admin@portal.local';

INSERT INTO lecturers (user_id, lecturer_code, department, academic_title, created_at, updated_at)
SELECT u.id, 'GV001', 'Khoa Công nghệ Thông tin', 'TS.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM users u WHERE u.email = 'lecturer@portal.local';

INSERT INTO students (user_id, student_code, major, cohort, created_at, updated_at)
SELECT u.id, 'SV001', 'Công nghệ phần mềm', 'K69', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM users u WHERE u.email = 'student@portal.local';
