# Phân công chi tiết — Son (Lead: Hạ tầng, Core Backend & Khung mẫu Frontend)

* **Khối lượng:** 18 tasks (`SON-01` → `SON-18`, chiếm ~40% tổng khối lượng code).
* **Vai trò thêm:** Review & Squash-merge Pull Request của 4 thành viên còn lại, duy trì CI/CD và định nghĩa hợp đồng API mẫu.
* **Trọng tâm ưu tiên số 1:** Hoàn thành **`SON-01` → `SON-05`** ở Đợt 1 để mở khóa cho cả 4 thành viên (`Hieu`, `Nam`, `Manh`, `Tung`) có khung Entity, Security và giao diện mẫu làm việc song song.

---

## Đợt 1: Nền tảng Hạ tầng, Database, Auth & Khung mẫu FE (Ưu tiên làm trước)

### `SON-01` — Cấu hình JPA, PostgreSQL, Flyway & Chuẩn hóa khung API Backend
* **Nhánh Git gợi ý:** `chore/db/son-jpa-flyway-setup`
* **Phụ thuộc:** Không (bắt đầu ngay).
* **Công việc cụ thể:**
  * Bổ sung `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core`, `flyway-database-postgresql` vào `backend/pom.xml`.
  * Cấu hình datasource kết nối PostgreSQL từ biến môi trường và profile `test` (dùng H2 hoặc Testcontainers để unit test chạy độc lập).
  * Tạo cấu trúc chuẩn `ApiResponse<T>`, `PageResponse<T>`, `BusinessException` và `GlobalExceptionHandler` để `Hieu` tái sử dụng thống nhất.

### `SON-02` — Flyway Migration V1 & JPA Entities nhóm Nền tảng
* **Nhánh Git gợi ý:** `feat/db/son-core-schema-entities`
* **Phụ thuộc:** `SON-01`
* **Công việc cụ thể:**
  * Viết script `V1__init_core_tables.sql` và tạo JPA Entities + Spring Data Repositories cho:
    * `Domain.AccountManagement`: `User`, `Student`, `Lecturer`, `Enterprise`, `Administrator`, `Role`, `Permission`.
    * `Domain.SystemMonitoring`: `AuditLog`, `IncidentRecord`.
    * `Services.FileStorage`: `FileMetadata`.

### `SON-03` — Flyway Migration V2, JPA Entities nhóm Nghiệp vụ & Seed Data
* **Nhánh Git gợi ý:** `feat/db/son-academic-workflow-entities`
* **Phụ thuộc:** `SON-02`
* **Công việc cụ thể:**
  * Viết `V2__init_business_tables.sql` và tạo JPA Entities + Repositories cho:
    * `Domain.RequirementManagement`: `Requirement`, `Milestone`, `RequirementReception`.
    * `Domain.ClassAndGroup`: `CourseClass`, `Assignment`, `StudentGroup`, `GroupInvitation`.
    * `Domain.ProjectExecution`: `MilestoneProgress`, `Submission`.
    * `Domain.Communication`: `DiscussionChannel`, `Comment`.
    * `Domain.Evaluation`: `AcademicEvaluation`, `EnterpriseAcceptance`.
  * Viết `V3__seed_dev_accounts.sql` tạo sẵn 4 vai trò, quyền cơ bản và 4 tài khoản mẫu (`admin`, `enterprise`, `lecturer`, `student`) để cả nhóm đăng nhập test ngay.

### `SON-04` — Xác thực JWT, Khóa tạm tài khoản & Phân quyền RBAC (`UC01`)
* **Nhánh Git gợi ý:** `feat/auth/son-jwt-rbac-login`
* **Phụ thuộc:** `SON-02`
* **Liên kết thiết kế:** `UC01`, `AuthenticationHandler`, `IdentityService`
* **Công việc cụ thể:**
  * Cấu hình Spring Security, BCrypt password encoder, bộ lọc JWT (`JwtAuthenticationFilter`) và `@PreAuthorize` theo Role/Permission.
  * Xử lý đếm số lần đăng nhập sai liên tiếp và khóa tạm 15 phút sau 5 lần sai.
  * Viết API `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me` kèm unit test.

### `SON-05` — Dựng khung mẫu Frontend (API Client, Auth Guard, Layout 4 vai trò)
* **Nhánh Git gợi ý:** `feat/fe-core/son-app-shell-api-client`
* **Phụ thuộc:** `SON-04`
* **Công việc cụ thể:**
  * Tạo wrapper `src/lib/api-client.ts` tự động gắn Bearer Token, chuẩn hóa xử lý lỗi HTTP.
  * Tạo `AuthContext` và bảo vệ route theo 4 phân khu độc lập để 3 thành viên FE không đụng file nhau:
    * `src/app/admin/*` (cho `Nam`)
    * `src/app/enterprise/*` & `src/app/discussions/*` (cho `Manh`)
    * `src/app/lecturer/*` & `src/app/student/*` (cho `Tung`)
  * Dựng Sidebar/Header chung và 1 component bảng + form mẫu đơn giản để 3 bạn FE copy cấu trúc.

---

## Đợt 2: Dịch vụ Kỹ thuật dùng chung (MinIO, Kafka, RBAC, Đăng ký/Duyệt DN)

### `SON-06` — Dịch vụ lưu trữ tệp MinIO & Kiểm tra mã băm SHA-256 (`Services.FileStorage`)
* **Nhánh Git gợi ý:** `feat/storage/son-minio-file-service`
* **Phụ thuộc:** `SON-02`, `SON-04`
* **Liên kết thiết kế:** `IFileStorage`, `FileStorageProxy`
* **Công việc cụ thể:**
  * Kết nối MinIO bucket, kiểm tra định dạng & giới hạn kích thước tệp tải lên, tính và lưu mã băm SHA-256 vào `FileMetadata` (`verifyIntegrity`).
  * Cung cấp API `POST /api/v1/files/upload`, `GET /api/v1/files/{id}/download`, `DELETE /api/v1/files/{id}`.

### `SON-07` — Dịch vụ Thông báo bất đồng bộ qua Apache Kafka (`Services.Notification`)
* **Nhánh Git gợi ý:** `feat/notification/son-kafka-notification-worker`
* **Phụ thuộc:** `SON-02`
* **Liên kết thiết kế:** `INotificationService`, `NotificationQueue`, `EmailGateway`
* **Công việc cụ thể:**
  * Cấu hình Spring Kafka Producer & Consumer lắng nghe sự kiện thông báo và lời mời nhóm.
  * Lưu trạng thái thông báo, gửi email/log và hỗ trợ cơ chế gửi lại thông báo lỗi (`retryPendingNotifications`), kèm API lấy danh sách thông báo của người dùng hiện tại.

### `SON-08` — API Quản lý ma trận phân quyền RBAC (`UC06`)
* **Nhánh Git gợi ý:** `feat/account/son-rbac-permissions-api`
* **Phụ thuộc:** `SON-04`
* **Liên kết thiết kế:** `UC06`, `AccessControlManager`
* **Công việc cụ thể:**
  * API `GET /api/v1/admin/roles` (danh sách vai trò kèm danh sách quyền) và `PUT /api/v1/admin/roles/{roleId}/permissions` cập nhật tập quyền cho vai trò (chặn tự gỡ quyền quản trị tối thiểu của Admin).

### `SON-09` — API Đăng ký tài khoản Doanh nghiệp & Admin xác minh (`UC02`, `UC04`)
* **Nhánh Git gợi ý:** `feat/enterprise/son-register-verify-api`
* **Phụ thuộc:** `SON-04`, `SON-06`, `SON-07`
* **Liên kết thiết kế:** `UC02`, `UC04`, `EnterpriseRegistrationHandler`, `BusinessVerificationHandler`
* **Công việc cụ thể:**
  * `POST /api/v1/enterprises/register`: Kiểm tra trùng email/mã số thuế, gắn `fileId` minh chứng pháp lý, tạo tài khoản ở trạng thái `PENDING_VERIFICATION`.
  * `GET /api/v1/admin/enterprises` và `PATCH /api/v1/admin/enterprises/{id}/verify`: Xử lý quyết định Phê duyệt / Từ chối / Yêu cầu bổ sung và đẩy thông báo qua Kafka.

---

## Đợt 3: Nghiệp vụ Backend đa bảng, WebSocket, Giám sát & Đồng bộ

### `SON-10` — API Giảng viên giao / cập nhật / hủy bài tập cho lớp học phần (`UC13`)
* **Nhánh Git gợi ý:** `feat/assignment/son-assign-task-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `SON-07`
* **Liên kết thiết kế:** `UC13`, `TaskAssignmentHandler`, `IClassAndGroupManagement`
* **Công việc cụ thể:**
  * `GET /api/v1/lecturer/classes`: Lấy danh sách lớp học phần do giảng viên phụ trách.
  * `POST /api/v1/lecturer/assignments`, `PUT /api/v1/lecturer/assignments/{id}`, `DELETE /api/v1/lecturer/assignments/{id}`: Sao chép bộ mốc từ yêu cầu đã tiếp nhận sang bài tập lớp, cấu hình hạn nộp & lượt nộp tối đa, bắn thông báo cho sinh viên lớp.

### `SON-11` — API Sinh viên lập nhóm, gửi/phản hồi lời mời & rời nhóm (`UC16`)
* **Nhánh Git gợi ý:** `feat/group/son-group-invitation-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `SON-07`
* **Liên kết thiết kế:** `UC16`, `GroupFormationManager`
* **Công việc cụ thể:**
  * API tạo nhóm trong phạm vi bài tập (kiểm tra sinh viên thuộc lớp và chưa có nhóm), gửi lời mời có thời hạn (`GroupInvitation`), phản hồi Chấp nhận / Từ chối, và rời nhóm / chuyển quyền trưởng nhóm.

### `SON-12` — API Cập nhật tiến độ & Nộp phiên bản sản phẩm theo mốc (`UC17`)
* **Nhánh Git gợi ý:** `feat/execution/son-progress-submission-api`
* **Phụ thuộc:** `SON-03`, `SON-06`, `SON-11`
* **Liên kết thiết kế:** `UC17`, `SubmissionProgressHandler`, `IProjectExecution`
* **Công việc cụ thể:**
  * `GET /api/v1/groups/{groupId}/milestones`: Xem tiến độ từng mốc và lịch sử phiên bản bài nộp.
  * `PATCH /api/v1/milestones/{milestoneId}/progress` và `POST /api/v1/milestones/{milestoneId}/submissions`: Kiểm tra quyền Trưởng nhóm, hạn nộp, số lượt nộp còn lại, gắn tệp từ MinIO và tự tăng số phiên bản (`v1, v2...`).

### `SON-13` — API & WebSocket Thảo luận 4 kênh kèm Kiểm duyệt (`UC15`)
* **Nhánh Git gợi ý:** `feat/discussion/son-discussion-websocket-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC15`, `DiscussionManager`, `ICommunication`
* **Công việc cụ thể:**
  * Cấu hình Spring WebSocket (STOMP endpoint `/ws`) và REST API mở kênh thảo luận theo phạm vi quyền (4 loại kênh trao đổi giữa DN – GV – SV), lấy danh sách bình luận, gửi bình luận thời gian thực và kiểm duyệt xóa mềm (`moderateComment`).

### `SON-14` — Ghi nhận AuditLog, Quản lý sự cố & Xuất báo cáo CSV/XLSX (`UC07`, `UC08`)
* **Nhánh Git gợi ý:** `feat/monitoring/son-audit-log-export-api`
* **Phụ thuộc:** `SON-02`, `SON-04`
* **Liên kết thiết kế:** `UC07`, `UC08`, `SystemMonitorManager`, `ISystemMonitoring`
* **Công việc cụ thể:**
  * Tạo helper/aspect ghi `AuditLog` cho các hành động đăng nhập, xác minh DN, phân quyền, giao bài, nộp bài, chấm điểm.
  * API lọc nhật ký hoạt động, lưu/cập nhật `IncidentRecord` (`UC07`) và xuất file báo cáo nhật ký định dạng CSV/XLSX (`UC08`).

### `SON-15` — Mock Hệ thống đào tạo & API Đồng bộ dữ liệu lớp học phần (`UC19`)
* **Nhánh Git gợi ý:** `feat/academic/son-training-sync-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC19`, `AcademicDataSyncHandler`, `IAcademicIntegration`
* **Công việc cụ thể:**
  * Xây dựng Mock Adapter `TrainingSystem` cung cấp dữ liệu mẫu theo học kỳ (lớp học phần, giảng viên, danh sách sinh viên).
  * API `POST /api/v1/admin/academic-sync?semester=...` đồng bộ chỉ đọc (upsert an toàn, không làm mất nhóm/bài tập đã có) và trả về `SyncResult` (số lớp/GV/SV thêm mới & cập nhật).

---

## Đợt 4: Xuất bảng điểm, Nâng cấp CI Database & Tích hợp toàn luồng

### `SON-16` — API Gia hạn mốc & Kết xuất bảng điểm bài tập CSV/XLSX (`UC14`)
* **Nhánh Git gợi ý:** `feat/evaluation/son-export-grades-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC14`, `IEvaluation.extendDeadline`, `IEvaluation.exportGrades`
* **Công việc cụ thể:**
  * `PATCH /api/v1/lecturer/milestones/{id}/deadline`: Gia hạn thời hạn nộp bài cho mốc.
  * `GET /api/v1/lecturer/assignments/{id}/grades/export`: Xuất bảng điểm tổng hợp các nhóm của bài tập ra file CSV/XLSX.

### `SON-17` — Bổ sung PostgreSQL Integration Test vào GitHub Actions CI
* **Nhánh Git gợi ý:** `ci/db/son-postgres-integration-test`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Công việc cụ thể:**
  * Cấu hình PostgreSQL service container (hoặc Testcontainers) trong `backend-ci` của `.github/workflows/ci.yml` để kiểm chứng toàn bộ script Flyway `V1..V3` và các bài test API quan trọng trên PostgreSQL thật.

### `SON-18` — Ghép nối cấu hình Full-stack & Kiểm thử khép kín toàn luồng Demo
* **Nhánh Git gợi ý:** `chore/deploy/son-e2e-smoke-verification`
* **Phụ thuộc:** Các task Backend & Frontend chính của cả nhóm đã merge vào `main`.
* **Công việc cụ thể:**
  * Rà soát CORS, biến môi trường, thêm cấu hình chạy trọn bộ Docker Compose (FE + BE + PostgreSQL + MinIO + Kafka) để sẵn sàng demo hoặc đưa lên server công khai.
