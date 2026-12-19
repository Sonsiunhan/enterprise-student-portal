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
    * `Domain.SystemMonitoring`: `AuditLog` (chỉ thêm / append-only, đủ các trường bắt buộc: `timestamp`, `actorId`, `sourceIp`, `responseStatus`, `businessResult`), `IncidentRecord`.
    * `Services.FileStorage`: `FileMetadata`.

### `SON-03` — Flyway Migration V2, JPA Entities nhóm Nghiệp vụ & Seed Data
* **Nhánh Git gợi ý:** `feat/db/son-academic-workflow-entities`
* **Phụ thuộc:** `SON-02`
* **Công việc cụ thể:**
  * Viết `V2__init_business_tables.sql` và tạo JPA Entities + Repositories cho:
    * `Domain.RequirementManagement`: `Requirement`, `Milestone` (mốc dự án gốc của doanh nghiệp), `RequirementReception` (ràng buộc duy nhất theo cặp `(requirementId, lecturerId)`).
    * `Domain.ClassAndGroup`: `CourseClass`, `Assignment`, `AssignmentMilestone` (mốc riêng sao chép cho từng bài tập lớp để chỉnh/gia hạn độc lập với mốc gốc), `StudentGroup`, `GroupInvitation`.
    * `Domain.ProjectExecution`: `MilestoneProgress` (tham chiếu `AssignmentMilestone` và `StudentGroup`), `Submission`.
    * `Domain.Communication`: `DiscussionChannel`, `Comment`.
    * `Domain.Evaluation`: `AcademicEvaluation`, `EnterpriseAcceptance`.
  * Viết `V3__seed_dev_accounts.sql` tạo sẵn 4 vai trò, quyền cơ bản và 4 tài khoản mẫu (`admin`, `enterprise`, `lecturer`, `student`) để cả nhóm đăng nhập test ngay.

### `SON-04` — Xác thực JWT, Khóa tạm tài khoản & Phân quyền RBAC (`UC01`)
* **Nhánh Git gợi ý:** `feat/auth/son-jwt-rbac-login`
* **Phụ thuộc:** `SON-02`
* **Liên kết thiết kế:** `UC01`, `AuthenticationHandler`, `IAuthentication`, `AccountManagementProxy`, `Domain.AccountManagement` (`User`), `PasswordEncoder`, `JwtTokenService`
* **Công việc cụ thể:**
  * Cấu hình Spring Security, `PasswordEncoder` (BCrypt), bộ lọc JWT (`JwtAuthenticationFilter`), `JwtTokenService` và `@PreAuthorize` theo Role/Permission.
  * Xử lý đếm số lần đăng nhập sai liên tiếp nguyên tử: **lần sai liên tiếp thứ 5 kích hoạt khóa tạm 15 phút**; đồng thời áp dụng chính sách **hết hiệu lực phiên sau 60 phút không có hoạt động** và kiểm tra trạng thái tài khoản/quyền khi truy cập.
  * Viết API `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me` kèm unit test.

### `SON-05` — Dựng khung mẫu Frontend (API Client, Auth Guard, Tích hợp DashboardShell 4 vai trò)
* **Nhánh Git gợi ý:** `feat/fe-core/son-app-shell-api-client`
* **Phụ thuộc:** `SON-04`
* **Công việc cụ thể:**
  * Tạo wrapper `src/lib/api-client.ts` tự động gắn Bearer Token, chuẩn hóa xử lý lỗi HTTP theo hợp đồng `ApiResponse`.
  * Tạo `AuthContext` và bảo vệ route theo 4 phân khu độc lập để 3 thành viên FE không đụng file nhau:
    * `src/app/admin/*` (cho `Nam`)
    * `src/app/enterprise/*` & `src/app/discussions/*` (cho `Manh`)
    * `src/app/lecturer/*` & `src/app/student/*` (cho `Tung`)
  * Nối `AuthContext` vào bộ khung `DashboardShell` (Thanh điều hướng nổi dạng Pill — **không dùng Sidebar dọc**) và các component UI chuẩn trong `src/components/ui/` theo [`docs/ui-ux/`](../ui-ux/README.md).

---

## Đợt 2: Dịch vụ Kỹ thuật dùng chung (MinIO, Kafka, RBAC, Đăng ký/Duyệt DN)

### `SON-06` — Dịch vụ lưu trữ tệp MinIO & Kiểm tra mã băm SHA-256 (`Services.FileStorage`)
* **Nhánh Git gợi ý:** `feat/storage/son-minio-file-service`
* **Phụ thuộc:** `SON-02`, `SON-04`
* **Liên kết thiết kế:** `IFileStorage`, `FileStorageProxy`, `FileMetadata`, `FileStream`
* **Công việc cụ thể:**
  * Kết nối MinIO bucket, kiểm tra phần mở rộng/MIME/nội dung theo đúng whitelist mục đích (**Minh chứng doanh nghiệp `UC02`/`UC04`:** `PDF, JPG, PNG`; **Tệp sản phẩm `UC17`:** `PDF, ZIP, DOCX`), giới hạn **50 MB/tệp** (và quota **2 GB/dự án nhóm**), tính và lưu mã băm SHA-256 vào `FileMetadata` (`verifyIntegrity`), có thao tác bù xóa tệp trên MinIO nếu lưu metadata DB thất bại.
  * Cung cấp API `POST /api/v1/files/upload`, `GET /api/v1/files/{id}/download`, `DELETE /api/v1/files/{id}`.

### `SON-07` — Dịch vụ Thông báo bất đồng bộ qua Apache Kafka (`Services.Notification`)
* **Nhánh Git gợi ý:** `feat/notification/son-kafka-notification-worker`
* **Phụ thuộc:** `SON-02`
* **Liên kết thiết kế:** `INotificationService`, `NotificationProxy`, `NotificationProducer`, `NotificationConsumer`, `EmailGateway`, `RetrySchedulerThread`
* **Công việc cụ thể:**
  * Cấu hình Spring Kafka tách rõ `NotificationProducer` (phát sự kiện lên topic `notification.events` sau khi giao dịch nghiệp vụ commit) và `NotificationConsumer` + `EmailGateway` + `RetrySchedulerThread` (nhận sự kiện, thử lại lỗi tạm thời theo khoảng chờ tăng dần có giới hạn, vượt giới hạn hoặc lỗi vĩnh viễn chuyển sang Dead Letter Queue `notification.dlq`).
  * Lưu trạng thái thông báo, gửi email/log cho các sự kiện nghiệp vụ (`UC02`, `UC04`, `UC09`, `UC10`, `UC13`, `UC14`, `UC16`, `UC17`), kèm API lấy danh sách thông báo của người dùng hiện tại.

### `SON-08` — API Quản lý ma trận phân quyền RBAC (`UC06`)
* **Nhánh Git gợi ý:** `feat/account/son-rbac-permissions-api`
* **Phụ thuộc:** `SON-04`
* **Liên kết thiết kế:** `UC06`, `AccessControlManager`, `IAccountAdministration`, `AccountManagementProxy`
* **Công việc cụ thể:**
  * API `GET /api/v1/admin/roles` (danh sách vai trò kèm danh sách quyền) và `PUT /api/v1/admin/roles/{roleId}/permissions` cập nhật tập quyền cho vai trò (chặn tự gỡ quyền quản trị tối thiểu của Admin và bảo đảm hiệu lực thay đổi quyền ngay với các phiên đang hoạt động).

### `SON-09` — API Đăng ký tài khoản Doanh nghiệp & Admin xác minh (`UC02`, `UC04`)
* **Nhánh Git gợi ý:** `feat/enterprise/son-register-verify-api`
* **Phụ thuộc:** `SON-04`, `SON-06`, `SON-07`
* **Liên kết thiết kế:** `UC02`, `UC04`, `EnterpriseRegistrationHandler`, `BusinessVerificationHandler`, `IAccountAdministration`, `AccountManagementProxy`, `IFileStorage`, `INotificationService`
* **Công việc cụ thể:**
  * `POST /api/v1/enterprises/register`: Kiểm tra trùng email/mã số thuế, gắn `fileId` minh chứng pháp lý (`PDF, JPG, PNG`), tạo tài khoản ở trạng thái `PENDING_VERIFICATION` và **phát thông báo tới Quản trị viên qua `INotificationService`/Kafka**.
  * `GET /api/v1/admin/enterprises` và `PATCH /api/v1/admin/enterprises/{id}/verify`: Xử lý quyết định Phê duyệt / Từ chối / Yêu cầu bổ sung và đẩy thông báo tới doanh nghiệp qua Kafka.

---

## Đợt 3: Nghiệp vụ Backend đa bảng, WebSocket, Giám sát & Đồng bộ

### `SON-10` — API Giảng viên giao / cập nhật / hủy bài tập cho lớp học phần (`UC13`)
* **Nhánh Git gợi ý:** `feat/assignment/son-assign-task-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `SON-07`
* **Liên kết thiết kế:** `UC13`, `TaskAssignmentHandler`, `ICourseDelivery` (`assignTask`, `updateAssignment`, `cancelAssignment`), `CourseProjectDeliveryProxy`, `INotificationService`
* **Công việc cụ thể:**
  * `GET /api/v1/lecturer/classes`: Lấy danh sách lớp học phần do giảng viên phụ trách.
  * `POST /api/v1/lecturer/assignments`, `PUT /api/v1/lecturer/assignments/{id}`, `DELETE /api/v1/lecturer/assignments/{id}`: Sao chép bộ mốc gốc (`Milestone`) của yêu cầu đã tiếp nhận thành bộ mốc riêng của lớp (`AssignmentMilestone`), cấu hình hạn nộp, số lượt nộp tối đa & quy mô nhóm; chỉ cho phép hủy giao (`cancelAssignment`) khi lớp chưa có nhóm nộp bài; bắn thông báo cho sinh viên lớp qua Kafka.

### `SON-11` — API Sinh viên lập nhóm, gửi/phản hồi lời mời, chuyển trưởng nhóm & rời/giải tán nhóm (`UC16`)
* **Nhánh Git gợi ý:** `feat/group/son-group-invitation-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `SON-07`
* **Liên kết thiết kế:** `UC16`, `GroupFormationManager`, `ICourseDelivery` (`createGroup`, `inviteMember`, `respondToInvitation`, `leaveGroup`, `transferLeader`, `disbandGroup`), `CourseProjectDeliveryProxy`, `INotificationService`
* **Công việc cụ thể:**
  * API tạo nhóm trong phạm vi bài tập (kiểm tra sinh viên thuộc lớp và chưa có nhóm), gửi lời mời có thời hạn (`GroupInvitation`) kèm thông báo qua Kafka, phản hồi Chấp nhận / Từ chối, rời nhóm, chuyển quyền trưởng nhóm (`transferLeader`) cho thành viên hợp lệ và giải tán nhóm (`disbandGroup`) khi chỉ còn 1 thành viên theo quy định `UC16`.

### `SON-12` — API Cập nhật tiến độ & Nộp phiên bản sản phẩm theo mốc (`UC17`)
* **Nhánh Git gợi ý:** `feat/execution/son-progress-submission-api`
* **Phụ thuộc:** `SON-03`, `SON-06`, `SON-11`
* **Liên kết thiết kế:** `UC17`, `SubmissionProgressHandler`, `IProjectWorkspace`, `CourseProjectDeliveryProxy`, `IFileStorage`, `INotificationService`
* **Công việc cụ thể:**
  * `GET /api/v1/groups/{groupId}/milestones`: Xem tiến độ từng `AssignmentMilestone` và lịch sử phiên bản bài nộp.
  * `PATCH /api/v1/milestones/{milestoneId}/progress` và `POST /api/v1/milestones/{milestoneId}/submissions`: Kiểm tra quyền Trưởng nhóm, hạn nộp của `AssignmentMilestone`, số lượt nộp còn lại, hỗ trợ idempotency chống nộp trùng, gắn tệp từ MinIO (`PDF, ZIP, DOCX`, có thao tác bù nếu lưu DB lỗi), tự tăng số phiên bản (`v1, v2...`) và phát thông báo.

### `SON-13` — API & WebSocket Thảo luận 4 kênh kèm Kiểm duyệt (`UC15`)
* **Nhánh Git gợi ý:** `feat/discussion/son-discussion-websocket-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC15`, `DiscussionWebSocketController`, `DiscussionManager`, `IProjectWorkspace`, `CourseProjectDeliveryProxy`, `Domain.Communication`, `DiscussionEventProducer`, `DiscussionEventConsumer`
* **Công việc cụ thể:**
  * Cấu hình Spring WebSocket hai chiều (STOMP endpoint `/ws`, **không dùng SSE**) và REST API mở kênh thảo luận theo phạm vi quyền (4 loại kênh trao đổi giữa DN – GV – SV), lấy danh sách bình luận và kiểm duyệt xóa mềm (`moderateComment`).
  * Tuân thủ luồng nghiệp vụ qua `Domain.Communication` rồi mới lưu `CommentRepository` (*Persist-before-Publish*), phát sự kiện có `eventId`/thứ tự lên Kafka topic `discussion.comments` để đồng bộ đa kết nối và hỗ trợ phục hồi khi reconnect.

### `SON-14` — Ghi nhận AuditLog bất đồng bộ, Quản lý sự cố & Xuất báo cáo CSV/XLSX (`UC07`, `UC08`)
* **Nhánh Git gợi ý:** `feat/monitoring/son-audit-log-export-api`
* **Phụ thuộc:** `SON-02`, `SON-04`
* **Liên kết thiết kế:** `UC07`, `UC08`, `SystemMonitoringManager`, `LogReportExportHandler`, `IAuditAndMonitoring`, `AuditAndMonitoringProxy`, `ExportResult`, `AuditLogger`
* **Công việc cụ thể:**
  * Xây dựng cơ chế phát và ghi `AuditLog` bất đồng bộ (không làm chặn phản hồi API; bản ghi append-only đủ `timestamp`, `actorId`, `sourceIp`, `responseStatus`, `businessResult`) cho các hành động đăng nhập, đổi mật khẩu, xác minh DN, phân quyền, giao bài, nộp bài, chấm điểm.
  * API lọc nhật ký hoạt động, lưu/cập nhật trạng thái xử lý `IncidentRecord` và **tác vụ định kỳ tự động kết xuất log mỗi 8 giờ** (`UC07`); API xuất file báo cáo nhật ký tùy chọn định dạng CSV/XLSX (`UC08`).

### `SON-15` — Mock Hệ thống đào tạo & API Đồng bộ dữ liệu lớp học phần (`UC19`)
* **Nhánh Git gợi ý:** `feat/academic/son-training-sync-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC19`, `AcademicDataSyncHandler`, `IAcademicIntegration`, `AcademicIntegrationProxy`, `AcademicSnapshot`, `SyncResult`
* **Công việc cụ thể:**
  * Xây dựng Mock Adapter `TrainingSystem` cung cấp dữ liệu mẫu chỉ đọc theo học kỳ (lớp học phần, giảng viên, danh sách sinh viên).
  * API `POST /api/v1/admin/academic-sync?semester=...` nạp và kiểm tra dữ liệu vào `AcademicSnapshot` ứng viên, chỉ áp dụng/công bố khi toàn bộ đợt hợp lệ (**nếu lỗi giữ nguyên dữ liệu đồng bộ trước đó**, không làm mất nhóm/bài tập đã có) và trả về `SyncResult` (số lớp/GV/SV thêm mới & cập nhật).

---

## Đợt 4: Xuất bảng điểm, Nâng cấp CI Database & Tích hợp toàn luồng

### `SON-16` — API Gia hạn mốc lớp & Kết xuất bảng điểm bài tập CSV/XLSX (`UC14`)
* **Nhánh Git gợi ý:** `feat/evaluation/son-export-grades-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC14`, `AcademicGradingManager`, `IProjectEvaluation` (`extendDeadline`, `exportGrades`), `CourseProjectDeliveryProxy`, `ExportResult`
* **Công việc cụ thể:**
  * `PATCH /api/v1/lecturer/milestones/{id}/deadline`: Gia hạn thời hạn nộp bài trên `AssignmentMilestone` của lớp học phần (không làm thay đổi mốc gốc của doanh nghiệp hay lớp khác).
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
