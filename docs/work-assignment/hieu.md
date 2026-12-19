# Phân công chi tiết — Hieu (Backend: CRUD & Tra cứu nghiệp vụ)

* **Khối lượng:** 7 tasks (`HIEU-01` → `HIEU-07`, chiếm ~15% tổng khối lượng code).
* **Phạm vi làm việc cố định:** Chỉ làm trong thư mục **`backend/`** (tầng Controller, DTO, Service), sử dụng sẵn các JPA Entities, Repositories, khung `ApiResponse` và phân quyền JWT do `Son` dựng ở `SON-01` → `SON-04`.
* **Kiểm tra bắt buộc trước mỗi lần tạo PR:**
  ```bash
  cd backend && mvn -B spotless:apply verify
  ```

---

## Danh sách 7 Task theo thứ tự thực hiện

### `HIEU-01` — API Xem/cập nhật Hồ sơ cá nhân & Đổi mật khẩu (`UC03`)
* **Nhánh Git bắt buộc:** `feat/profile/hieu-profile-password-api`
* **Phụ thuộc:** `SON-02`, `SON-04` *(bắt đầu sau khi `SON-04` đã merge vào `main`)*
* **Liên kết thiết kế:** `UC03`, `ProfileManager`, `IAccountAdministration` (`getProfile`, `updateProfile`), `IAuthentication` (`changePassword`), `AccountManagementProxy`
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/profile/me`: Trả về thông tin hồ sơ của người dùng đang đăng nhập (ẩn trường `passwordHash`).
  * `PUT /api/v1/profile/me`: Cập nhật họ tên, số điện thoại, thông tin mô tả cá nhân/doanh nghiệp (có kiểm tra dữ liệu đầu vào `@Valid`; lỗi dữ liệu giữ nguyên dữ liệu cũ để người dùng nhập lại).
  * `PUT /api/v1/profile/password`: Kiểm tra mật khẩu hiện tại đúng mới cho phép cập nhật mật khẩu mới (mã hóa bằng `PasswordEncoder`).

### `HIEU-02` — API Admin tìm kiếm, chỉnh sửa & khóa/mở khóa Tài khoản (`UC05`)
* **Nhánh Git bắt buộc:** `feat/account/hieu-admin-user-management-api`
* **Phụ thuộc:** `SON-02`, `SON-04`
* **Liên kết thiết kế:** `UC05`, `UserAccountManager`, `IAccountAdministration`, `AccountManagementProxy`
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/admin/accounts`: Tìm kiếm theo từ khóa (tên/email) và lọc theo vai trò (`role`) hoặc trạng thái (`status`), có phân trang.
  * `PUT /api/v1/admin/accounts/{id}`: Cập nhật thông tin cơ bản hoặc vai trò của tài khoản.
  * `PATCH /api/v1/admin/accounts/{id}/status`: Khóa hoặc mở khóa tài khoản — **bắt buộc chặn trường hợp Admin tự khóa chính tài khoản đang đăng nhập của mình** và vô hiệu hóa phiên truy cập của tài khoản bị khóa.

### `HIEU-03` — API Doanh nghiệp quản lý Yêu cầu & Bộ mốc dự án gốc (`UC09`)
* **Nhánh Git bắt buộc:** `feat/requirement/hieu-enterprise-requirement-crud`
* **Phụ thuộc:** `SON-03`, `SON-04`, `SON-07` *(nếu chưa có `SON-07`, tách phần gọi `INotificationService` hoặc mock interface trước)*
* **Liên kết thiết kế:** `UC09`, `RequirementManager`, `IRequirementCatalog`, `RequirementCatalogProxy`, `INotificationService`
* **Đầu ra cần hoàn thành:**
  * `POST /api/v1/enterprise/requirements`: Tạo yêu cầu mới kèm danh sách các mốc dự án gốc (`Milestone`: tên mốc, mô tả sản phẩm bàn giao, thứ tự, thời hạn dự kiến).
  * `GET /api/v1/enterprise/requirements`: Lấy danh sách các yêu cầu do chính doanh nghiệp đang đăng nhập tạo.
  * `PUT /api/v1/enterprise/requirements/{id}` và `PATCH /api/v1/enterprise/requirements/{id}/status`: Cập nhật nội dung/mốc gốc, chuyển trạng thái vòng đời (`DRAFT` → `PUBLISHED` → `CLOSED`), và phát thông báo qua `INotificationService` nếu yêu cầu đang có giảng viên tiếp nhận.
  * `DELETE /api/v1/enterprise/requirements/{id}`: Chỉ cho phép xóa khi yêu cầu **chưa được giảng viên nào tiếp nhận**.

### `HIEU-04` — API Giảng viên tìm kiếm, xem chi tiết & Tiếp nhận Yêu cầu (`UC11`, `UC12`)
* **Nhánh Git bắt buộc:** `feat/requirement/hieu-search-receive-requirement-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `HIEU-03`
* **Liên kết thiết kế:** `UC11` (`RequirementSearchEngine`, `IRequirementQuery`, `RequirementCatalogProxy`), `UC12` (`RequirementReceptionHandler`, `ICourseDelivery`, `CourseProjectDeliveryProxy`)
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/requirements`: Tìm kiếm & lọc danh sách các yêu cầu đang ở trạng thái công khai (`PUBLISHED`) theo từ khóa, lĩnh vực, doanh nghiệp.
  * `GET /api/v1/requirements/{id}`: Xem chi tiết yêu cầu kèm danh sách các mốc dự án gốc.
  * `POST /api/v1/requirements/{id}/receive`: Ghi nhận giảng viên tiếp nhận yêu cầu vào bảng `RequirementReception` trong cùng giao dịch kiểm tra trạng thái/hạn mở đăng ký — **chỉ chặn trùng theo cặp `(requirementId, lecturerId)`** (nhiều giảng viên khác nhau được phép cùng tiếp nhận 1 yêu cầu khi còn mở đăng ký).
  * `DELETE /api/v1/requirements/{id}/receive`: Hủy tiếp nhận nếu yêu cầu đó **chưa được giảng viên giao thành bài tập cho lớp học phần**.

### `HIEU-05` — API Doanh nghiệp xem bài nộp & Nghiệm thu theo mốc (`UC10`)
* **Nhánh Git bắt buộc:** `feat/evaluation/hieu-enterprise-acceptance-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC10`, `EnterpriseAcceptanceHandler`, `IProjectEvaluation` (`saveAcceptance`), `CourseProjectDeliveryProxy`, `INotificationService`
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/enterprise/milestones/{milestoneId}/submissions`: Lấy danh sách bài nộp mới nhất của các nhóm sinh viên thực hiện yêu cầu thuộc doanh nghiệp mình.
  * `POST /api/v1/enterprise/submissions/{submissionId}/acceptance`: Lưu hoặc cập nhật góp ý thực tiễn và trạng thái nghiệm thu (`APPROVED`, `NEEDS_REVISION`, `REJECTED`) vào `EnterpriseAcceptance`, kèm phát thông báo kết quả nghiệm thu qua `INotificationService`.

### `HIEU-06` — API Giảng viên xem bài nộp, Chấm điểm & Công bố điểm (`UC14`)
* **Nhánh Git bắt buộc:** `feat/evaluation/hieu-lecturer-grading-api`
* **Phụ thuộc:** `SON-03`, `SON-04`
* **Liên kết thiết kế:** `UC14`, `AcademicGradingManager`, `IProjectEvaluation` (`saveGrade`, `publishGrade`), `CourseProjectDeliveryProxy`, `INotificationService`
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/lecturer/milestones/{milestoneId}/submissions`: Xem tiến độ và các bài nộp của các nhóm theo từng `AssignmentMilestone` trong lớp học phần do giảng viên phụ trách.
  * `POST /api/v1/lecturer/submissions/{submissionId}/grade`: Lưu điểm số học thuật (kiểm tra thang điểm hợp lệ `0.0 – 10.0`) và nhận xét vào `AcademicEvaluation` (trạng thái nháp chưa công bố).
  * `PATCH /api/v1/lecturer/evaluations/{evaluationId}/publish`: Chuyển trạng thái công bố (`published = true`) để sinh viên được phép xem điểm và phát thông báo công bố điểm qua `INotificationService`.

### `HIEU-07` — API Sinh viên xem Kết quả đánh giá tổng hợp (`UC18`)
* **Nhánh Git bắt buộc:** `feat/evaluation/hieu-student-results-api`
* **Phụ thuộc:** `SON-03`, `SON-04`, `HIEU-05`, `HIEU-06`
* **Liên kết thiết kế:** `UC18`, `EvaluationViewHandler`, `IProjectEvaluation` (`getAcademicResults`, `getAcceptanceResults`), `CourseProjectDeliveryProxy`
* **Đầu ra cần hoàn thành:**
  * `GET /api/v1/student/groups/{groupId}/evaluations`: Kiểm tra sinh viên có thuộc nhóm `groupId` hay không; trả về danh sách theo từng mốc gồm:
    * Kết quả đánh giá học thuật của Giảng viên (`queryPublishedGrades` — **chỉ trả về các bản ghi đã `published = true`**).
    * Kết quả nghiệm thu và góp ý thực tiễn của Doanh nghiệp (`queryEnterpriseAcceptances`).
