# Phân công chi tiết — Nam (Frontend: Đăng nhập, Hồ sơ & Phân hệ Quản trị viên)

* **Khối lượng:** 7 tasks (`NAM-01` → `NAM-07`, chiếm ~15% tổng khối lượng code).
* **Phạm vi làm việc cố định:** Chỉ làm trong thư mục **`frontend/src/app/(auth)/login`**, **`frontend/src/app/profile`**, và **`frontend/src/app/admin/*`** — tách biệt hoàn toàn với thư mục của `Manh` và `Tung` để không bị xung đột file.
* **Cách làm khi API Backend chưa merge xong:** Ngay sau khi `SON-05` hoàn tất trên `main`, bạn có thể dựng giao diện bằng dữ liệu giả (mock) trước, sau đó nối vào `apiClient` khi task Backend tương ứng đã được merge vào `main` (**tuyệt đối không tự kéo nhánh chưa merge của người khác**).
* **Quy chuẩn giao diện bắt buộc:** Tuân thủ [`docs/ui-ux/README.md`](../ui-ux/README.md) & [`sitemap-and-layouts.md`](../ui-ux/sitemap-and-layouts.md) (tái sử dụng `DashboardShell`, `PageHeader`, bộ component `@/components/ui/*` và đối chiếu trang mẫu `/ui-preview`).
* **Kiểm tra bắt buộc trước mỗi lần tạo PR:**
  ```bash
  cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build
  ```

---

## Danh sách 7 Task theo thứ tự thực hiện

### `NAM-01` — Giao diện Đăng nhập chung 4 vai trò (`UC01`)
* **Nhánh Git bắt buộc:** `feat/auth/nam-signin-page`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-04`
* **Liên kết thiết kế:** `UC01`, `SignInForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/login` gồm form nhập Email/Tên đăng nhập và Mật khẩu (có kiểm tra không để trống, định dạng hợp lệ).
  * Gọi API `POST /api/v1/auth/login`, lưu trạng thái vào `AuthContext` và tự điều hướng về trang chính tương ứng với vai trò (`Admin`, `Enterprise`, `Lecturer`, `Student`).
  * Hiển thị rõ thông báo lỗi khi sai tài khoản/mật khẩu hoặc khi tài khoản đang bị khóa tạm 15 phút (lần sai liên tiếp thứ 5).

### `NAM-02` — Giao diện Quản lý hồ sơ cá nhân & Đổi mật khẩu (`UC03`)
* **Nhánh Git bắt buộc:** `feat/profile/nam-profile-page`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-01`
* **Liên kết thiết kế:** `UC03`, `ProfileManagementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/profile` gồm 2 khu vực rõ ràng:
    1. Form xem và cập nhật thông tin hồ sơ cá nhân (`GET` / `PUT /api/v1/profile/me`).
    2. Form đổi mật khẩu (nhập mật khẩu hiện tại, mật khẩu mới, xác nhận mật khẩu mới khớp nhau → gọi `PUT /api/v1/profile/password`).
  * Khi dữ liệu hồ sơ không hợp lệ hoặc mật khẩu cũ sai: hiển thị thông báo lỗi rõ ràng, giữ nguyên phiên chỉnh sửa để người dùng nhập lại (kèm lựa chọn Hủy).

### `NAM-03` — Giao diện Admin xác minh tài khoản Doanh nghiệp (`UC04`)
* **Nhánh Git bắt buộc:** `feat/admin/nam-enterprise-verification-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-06`, `SON-09`
* **Liên kết thiết kế:** `UC04`, `BusinessVerificationForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/admin/enterprises` hiển thị danh sách doanh nghiệp đăng ký (lọc theo trạng thái `Chờ xác minh`, `Đã duyệt`, `Từ chối`).
  * Modal/khung xem chi tiết thông tin pháp lý, nút xem/tải tệp minh chứng đính kèm và 3 nút hành động: **Phê duyệt**, **Yêu cầu bổ sung**, **Từ chối** (kèm ô nhập lý do phản hồi).

### `NAM-04` — Giao diện Admin quản lý tài khoản người dùng (`UC05`)
* **Nhánh Git bắt buộc:** `feat/admin/nam-account-management-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-02`
* **Liên kết thiết kế:** `UC05`, `AccountManagementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/admin/accounts` gồm thanh tìm kiếm theo tên/email, bộ lọc theo vai trò và trạng thái hoạt động.
  * Bảng danh sách tài khoản có phân trang, nút chỉnh sửa thông tin cơ bản và nút Khóa / Mở khóa tài khoản (có hộp thoại xác nhận trước khi khóa).

### `NAM-05` — Giao diện Admin cấu hình ma trận phân quyền RBAC (`UC06`)
* **Nhánh Git bắt buộc:** `feat/admin/nam-access-control-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-08`
* **Liên kết thiết kế:** `UC06`, `AccessControlForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/admin/permissions` hiển thị bảng ma trận: các dòng là danh sách Quyền (`Permission`), các cột là Vai trò (`Role`), sử dụng ô checkbox trực quan.
  * Nút **Lưu cấu hình phân quyền** gọi `PUT /api/v1/admin/roles/{roleId}/permissions` và thông báo kết quả cập nhật.

### `NAM-06` — Giao diện Admin giám sát nhật ký & Xuất báo cáo (`UC07`, `UC08`)
* **Nhánh Git bắt buộc:** `feat/admin/nam-monitoring-export-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-14`
* **Liên kết thiết kế:** `UC07`, `UC08`, `SystemMonitorForm`, `LogReportExportForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/admin/monitoring` hiển thị bảng nhật ký hoạt động (`AuditLog`) với bộ lọc theo khoảng thời gian, loại hành động, người thực hiện.
  * Phần ghi nhận / cập nhật trạng thái xử lý sự cố (`IncidentRecord` — `UC07`).
  * Nút **Xuất báo cáo nhật ký** cho phép chọn định dạng (`CSV` hoặc `XLSX`) để tải tệp báo cáo về máy (`UC08`).

### `NAM-07` — Giao diện Admin đồng bộ dữ liệu lớp học phần (`UC19`)
* **Nhánh Git bắt buộc:** `feat/admin/nam-academic-sync-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-15`
* **Liên kết thiết kế:** `UC19`, `AcademicSyncForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/admin/academic-sync` cho phép chọn Học kỳ (VD: `2026-1`, `2026-2`) và bấm nút **Đồng bộ dữ liệu đào tạo** (có trạng thái loading khi đang đồng bộ).
  * Hiển thị thẻ tóm tắt kết quả trả về từ `SyncResult`: số lớp học phần, số giảng viên và số sinh viên vừa thêm mới / cập nhật thành công.
