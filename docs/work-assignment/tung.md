# Phân công chi tiết — Tung (Frontend: Phân hệ Giảng viên & Sinh viên)

* **Khối lượng:** 7 tasks (`TUNG-01` → `TUNG-07`, chiếm ~15% tổng khối lượng code).
* **Phạm vi làm việc cố định:** Chỉ làm trong thư mục **`frontend/src/app/lecturer/*`** và **`frontend/src/app/student/*`** — không đụng vào thư mục của `Nam` và `Manh`.
* **Cách làm khi API Backend chưa merge xong:** Ngay sau khi `SON-05` hoàn tất trên `main`, bạn có thể dựng giao diện bằng dữ liệu giả (mock) trước, sau đó nối vào `apiClient` khi task Backend tương ứng đã được merge vào `main` (**tuyệt đối không tự kéo nhánh chưa merge của người khác**).
* **Quy chuẩn giao diện bắt buộc:** Tuân thủ [`docs/ui-ux/README.md`](../ui-ux/README.md) & [`sitemap-and-layouts.md`](../ui-ux/sitemap-and-layouts.md) (tái sử dụng `DashboardShell`, `PageHeader`, bộ component `@/components/ui/*` và đối chiếu trang mẫu `/ui-preview`).
* **Kiểm tra bắt buộc trước mỗi lần tạo PR:**
  ```bash
  cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build
  ```

---

## Phần A: Phân hệ Giảng viên (3 Tasks)

### `TUNG-01` — Giao diện Giảng viên tìm kiếm & Tiếp nhận Yêu cầu (`UC11`, `UC12`)
* **Nhánh Git bắt buộc:** `feat/requirement/tung-search-receive-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-04`
* **Liên kết thiết kế:** `UC11`, `UC12`, `SearchRequirementForm`, `ReceiveRequirementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/lecturer/requirements` cho phép tìm kiếm theo từ khóa, lọc danh sách yêu cầu công khai của các doanh nghiệp và xem chi tiết nội dung + danh sách mốc dự án gốc (`UC11`).
  * Nút **Tiếp nhận yêu cầu** và danh sách các yêu cầu giảng viên đã tiếp nhận kèm nút **Hủy tiếp nhận** (nếu chưa giao thành bài tập cho lớp — `UC12`).

### `TUNG-02` — Giao diện Giảng viên giao bài tập cho lớp học phần (`UC13`)
* **Nhánh Git bắt buộc:** `feat/assignment/tung-assign-task-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-10`
* **Liên kết thiết kế:** `UC13`, `AssignTaskForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/lecturer/assignments` hiển thị danh sách bài tập đã giao theo từng lớp học phần giảng viên phụ trách.
  * Biểu mẫu **Giao bài tập mới**: chọn Lớp học phần → chọn Yêu cầu đã tiếp nhận → tùy chỉnh hạn nộp, số lượt nộp tối đa, quy mô nhóm cho từng mốc rồi phát hành bài tập (hỗ trợ cập nhật hoặc hủy bài tập khi chưa có nhóm nộp bài).

### `TUNG-03` — Giao diện Giảng viên theo dõi tiến độ, Chấm điểm & Xuất Excel (`UC14`)
* **Nhánh Git bắt buộc:** `feat/grading/tung-tracking-grading-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-06`, `SON-16`
* **Liên kết thiết kế:** `UC14`, `SubmissionGradingForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/lecturer/grading` cho phép chọn Bài tập → chọn Mốc để xem bảng tiến độ & bài nộp của tất cả các nhóm sinh viên trong lớp (kèm nút tải tệp bài nộp).
  * Form nhập điểm số (`0 – 10`), nhận xét học thuật, nút **Công bố điểm** cho sinh viên, nút **Gia hạn thời hạn mốc**, và nút **Xuất bảng điểm (CSV/XLSX)**.

---

## Phần B: Phân hệ Sinh viên (4 Tasks)

### `TUNG-04` — Giao diện Sinh viên xem bài tập lớp, Tạo nhóm & Mời thành viên (`UC16` — Phần 1)
* **Nhánh Git bắt buộc:** `feat/group/tung-group-formation-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-11`
* **Liên kết thiết kế:** `UC16`, `GroupManagementForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/student/assignments` hiển thị các bài tập được giao trong lớp học phần của sinh viên.
  * Trang `/student/groups` cho phép sinh viên chưa có nhóm bấm **Tạo nhóm mới** (đặt tên nhóm, tự trở thành Trưởng nhóm) và ô tìm sinh viên cùng lớp để bấm **Gửi lời mời vào nhóm**.

### `TUNG-05` — Giao diện Phản hồi lời mời nhóm, Chuyển trưởng nhóm & Rời/Giải tán nhóm (`UC16` — Phần 2)
* **Nhánh Git bắt buộc:** `feat/group/tung-group-invitation-actions`
* **Phụ thuộc bắt đầu:** `TUNG-04` | **Ghép API thật:** `SON-11`
* **Liên kết thiết kế:** `UC16`, `GroupManagementForm`
* **Đầu ra cần hoàn thành:**
  * Khu vực hiển thị danh sách lời mời tham gia nhóm đang chờ phản hồi với 2 nút **Chấp nhận** / **Từ chối**.
  * Hiển thị danh sách thành viên hiện tại của nhóm kèm các chức năng **Rời nhóm**, **Chuyển quyền Trưởng nhóm** cho thành viên hợp lệ và **Giải tán nhóm** (khi nhóm chỉ còn 1 thành viên theo quy định `UC16`, đều có `<ConfirmDialog />` xác nhận).

### `TUNG-06` — Giao diện Trưởng nhóm cập nhật tiến độ & Nộp sản phẩm theo mốc (`UC17`)
* **Nhánh Git bắt buộc:** `feat/execution/tung-progress-submission-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `SON-06`, `SON-12`
* **Liên kết thiết kế:** `UC17`, `ProgressAndSubmissionForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/student/submissions` hiển thị danh sách các mốc của bài tập nhóm kèm hạn nộp và số lượt nộp còn lại.
  * Cho phép Trưởng nhóm kéo/nhập cập nhật `% tiến độ` + ghi chú công việc, và form tải tệp sản phẩm nộp lên mốc tương ứng (kiểm tra phía client đúng định dạng `PDF, ZIP, DOCX` và tối đa `50 MB/tệp`).
  * Bảng lịch sử các phiên bản bài nộp của nhóm tại mốc đó (`v1, v2...`, thời điểm nộp, người nộp, nút tải lại tệp).

### `TUNG-07` — Giao diện Sinh viên xem kết quả đánh giá (`UC18`)
* **Nhánh Git bắt buộc:** `feat/evaluation/tung-evaluation-result-ui`
* **Phụ thuộc bắt đầu:** `SON-05` | **Ghép API thật:** `HIEU-07`
* **Liên kết thiết kế:** `UC18`, `EvaluationResultForm`
* **Đầu ra cần hoàn thành:**
  * Trang `/student/results` hiển thị kết quả của nhóm theo từng mốc bài tập, chia rõ 2 thẻ thông tin độc lập:
    1. **Đánh giá học thuật (Giảng viên):** Điểm số và nhận xét (hiển thị trạng thái *"Chưa công bố"* nếu giảng viên chưa bấm công bố).
    2. **Nghiệm thu thực tiễn (Doanh nghiệp):** Trạng thái nghiệm thu và góp ý chi tiết từ doanh nghiệp.
