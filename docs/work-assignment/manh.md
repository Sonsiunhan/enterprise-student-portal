# Phân công chi tiết — Manh (Frontend: Phân hệ Doanh nghiệp & Thảo luận)

* **Khối lượng:** 7 tasks (`MANH-01` → `MANH-07`, chiếm ~15% tổng khối lượng code).
* **Phạm vi làm việc cố định:** Chỉ làm trong thư mục **`frontend/src/app/(auth)/register-enterprise`**, **`frontend/src/app/enterprise/*`**, và **`frontend/src/app/discussions/*`** — không đụng vào thư mục của `Nam` và `Tung`.
* **Cách làm khi API Backend chưa merge xong:** Ngay sau khi `SON-05` hoàn tất trên `main`, bạn có thể dựng giao diện bằng dữ liệu giả (mock) trước, sau đó nối vào `apiClient` khi task Backend tương ứng đã được merge vào `main` (**tuyệt đối không tự kéo nhánh chưa merge của người khác**).
* **Quy chuẩn giao diện bắt buộc:** Tuân thủ [`docs/ui-ux/README.md`](../ui-ux/README.md) & [`sitemap-and-layouts.md`](../ui-ux/sitemap-and-layouts.md) (tái sử dụng `DashboardShell`, `PageHeader`, bộ component `@/components/ui/*` và đối chiếu trang mẫu `/ui-preview`).
* **Kiểm tra bắt buộc trước mỗi lần tạo PR:**
  ```bash
  cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build
  ```

---

## Danh sách 7 Task theo thứ tự thực hiện

### `MANH-01` — Giao diện Đăng ký tài khoản Doanh nghiệp & Tải minh chứng (`UC02`)
* **Nhánh Git bắt buộc:** `feat/enterprise/manh-signup-page`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-06`, `SON-09`
* **Liên kết thiết kế:** `UC02`, `EnterpriseSignUpForm`
* **Đầu ra cần hoàn thành:**
  * Trang công khai `/register-enterprise` cho phép doanh nghiệp nhập: Tên doanh nghiệp, Mã số thuế, Email liên hệ, Mật khẩu, Người đại diện, Mô tả/Website.
  * Ô chọn tải lên tệp hồ sơ minh chứng pháp lý (`PDF, JPG, PNG`, tối đa `50 MB/tệp`, kiểm tra phía client) → upload qua API tệp rồi gửi form đăng ký.
  * Màn hình thông báo đăng ký thành công và nhắc doanh nghiệp chờ Quản trị viên xác minh.

### `MANH-02` — Giao diện Danh sách Yêu cầu của Doanh nghiệp (`UC09` — Phần 1)
* **Nhánh Git bắt buộc:** `feat/requirement/manh-requirement-list-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-03`
* **Liên kết thiết kế:** `UC09`, `RequirementManagementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/enterprise/requirements` hiển thị danh sách các yêu cầu dự án của doanh nghiệp kèm bộ lọc theo trạng thái (`Nháp`, `Công khai`, `Đã đóng`).
  * Các nút thao tác nhanh trên từng yêu cầu: Xem/Sửa, Chuyển trạng thái (Công khai / Đóng), và Xóa yêu cầu (kèm hộp thoại xác nhận; vô hiệu hóa nút xóa nếu yêu cầu đã có giảng viên nhận).

### `MANH-03` — Biểu mẫu Tạo/Sửa Yêu cầu & Thiết lập Bộ mốc dự án gốc (`UC09` — Phần 2)
* **Nhánh Git bắt buộc:** `feat/requirement/manh-requirement-milestone-form`
* **Phụ thuộc bắt đầu:** `SON-05`, `MANH-02` | **Ghép API thật:** `HIEU-03`
* **Liên kết thiết kế:** `UC09`, `RequirementManagementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/enterprise/requirements/new` và `/enterprise/requirements/[id]/edit` nhập tiêu đề, mục tiêu, mô tả bài toán, công nghệ yêu cầu, thời hạn tổng thể.
  * Khu vực **Thiết lập danh sách Mốc dự án gốc (`Milestone`)** động ngay trên form: thêm mốc mới, sửa tên mốc / yêu cầu bàn giao / hạn dự kiến, sắp xếp thứ tự hoặc xóa mốc trước khi bấm Lưu.

### `MANH-04` — Giao diện Doanh nghiệp tra cứu Nhóm & Bài nộp theo mốc (`UC10` — Phần 1)
* **Nhánh Git bắt buộc:** `feat/acceptance/manh-submission-review-list`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-06`, `HIEU-05`
* **Liên kết thiết kế:** `UC10`, `MilestoneAcceptanceForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/enterprise/acceptances` cho phép doanh nghiệp chọn Yêu cầu → chọn Mốc dự án để xem danh sách các nhóm sinh viên đã nộp sản phẩm.
  * Hiển thị thông tin phiên bản bài nộp (`v1, v2...`), thời gian nộp, ghi chú của nhóm và nút tải tệp sản phẩm từ hệ thống về kiểm tra.

### `MANH-05` — Biểu mẫu Góp ý thực tiễn & Nghiệm thu theo mốc (`UC10` — Phần 2)
* **Nhánh Git bắt buộc:** `feat/acceptance/manh-milestone-acceptance-form`
* **Phụ thuộc bắt đầu:** `MANH-04` | **Ghép API thật:** `HIEU-05`
* **Liên kết thiết kế:** `UC10`, `MilestoneAcceptanceForm`
* **Đầu ra cần hoàn thành:**
  * Biểu mẫu / Drawer ngay tại chi tiết bài nộp cho phép doanh nghiệp nhập nhận xét thực tiễn và chọn trạng thái nghiệm thu (`Đạt nghiệm thu`, `Cần chỉnh sửa`, `Chưa đạt`).
  * Hiển thị lịch sử / kết quả nghiệm thu đã lưu trên danh sách bài nộp.

### `MANH-06` — Giao diện 4 Kênh thảo luận & Gửi bình luận (`UC15` — Phần 1)
* **Nhánh Git bắt buộc:** `feat/discussion/manh-discussion-channel-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-13`
* **Liên kết thiết kế:** `UC15`, `DiscussionForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/discussions` hiển thị cột danh sách kênh thảo luận mà vai trò hiện tại được phép truy cập (trong 4 loại kênh trao đổi giữa Doanh nghiệp – Giảng viên – Sinh viên).
  * Khung hiển thị danh sách bình luận theo thời gian và ô nhập gửi bình luận mới qua API.

### `MANH-07` — Nhận bình luận thời gian thực (WebSocket) & Kiểm duyệt (`UC15` — Phần 2)
* **Nhánh Git bắt buộc:** `feat/discussion/manh-realtime-moderation-ui`
* **Phụ thuộc bắt đầu:** `MANH-06` | **Ghép API thật:** `SON-13`
* **Liên kết thiết kế:** `UC15`, `DiscussionForm`
* **Đầu ra cần hoàn thành:**
  * Kết nối client WebSocket tới endpoint `/ws` của Backend để tự động hiển thị bình luận mới ngay khi có người gửi trong kênh đang mở mà không cần tải lại trang.
  * Thêm nút **Ẩn / Kiểm duyệt bình luận** (chỉ hiển thị với vai trò có thẩm quyền kiểm duyệt như Giảng viên / Quản trị viên).
