# Kế hoạch phân công công việc & Phụ thuộc Task (5 Thành viên)

Tài liệu này chia nhỏ toàn bộ khối lượng hiện thực hóa mã nguồn cho **19 Use Cases (`UC01` → `UC19`)** dựa trên 10 tài liệu phân tích & thiết kế kiến trúc chính thức của nhóm thành **46 task nhỏ, độc lập (mỗi task tương ứng 1 Pull Request gọn trong 1–2 ngày)**.

---

## 1. Tổng quan phân bổ vai trò & Tỷ trọng công việc

| Thành viên | Vai trò chuyên trách | Số lượng Task | Tỷ trọng Code | Chi tiết công việc |
| :--- | :--- | :---: | :---: | :--- |
| **Son** *(Lead)* | Hạ tầng, Database/Entities, Auth/Security, MinIO/Kafka/WebSocket, Core BE & Khung mẫu FE | **18 tasks** (`SON-01` → `SON-18`) | **~40%** | [Xem chi tiết `./son.md`](./son.md) |
| **Hieu** | Backend CRUD & Tra cứu nghiệp vụ (theo mẫu Controller/Service có sẵn của `Son`) | **7 tasks** (`HIEU-01` → `HIEU-07`) | **~15%** | [Xem chi tiết `./hieu.md`](./hieu.md) |
| **Nam** | Frontend — Đăng nhập, Hồ sơ cá nhân & Phân hệ Quản trị viên (`Admin`) | **7 tasks** (`NAM-01` → `NAM-07`) | **~15%** | [Xem chi tiết `./nam.md`](./nam.md) |
| **Manh** | Frontend — Phân hệ Doanh nghiệp (`Enterprise`) & Thảo luận (`Discussion`) | **7 tasks** (`MANH-01` → `MANH-07`) | **~15%** | [Xem chi tiết `./manh.md`](./manh.md) |
| **Tung** | Frontend — Phân hệ Giảng viên (`Lecturer`) & Sinh viên (`Student`) | **7 tasks** (`TUNG-01` → `TUNG-07`) | **~15%** | [Xem chi tiết `./tung.md`](./tung.md) |
| **Tổng cộng** | **Đủ 19/19 Use Cases (cả Backend & Frontend)** | **46 tasks** | **100%** | — |

### Nguyên tắc tổ chức để tránh xung đột (Conflict) và quá tải
* **Chuyên môn hóa cố định cho 4 thành viên:** `Hieu` chỉ làm Backend CRUD; `Nam`, `Manh`, `Tung` chỉ làm Frontend và mỗi người phụ trách **thư mục route riêng biệt** (`src/app/admin/*`, `src/app/enterprise/*`, `src/app/lecturer/*` & `src/app/student/*`) nên gần như không bao giờ đụng chung file gây conflict.
* **Không tự ý lấy code từ nhánh chưa merge của người khác:** Xem quy tắc tại [`docs/git/workflow.md`](../git/workflow.md). Các task Frontend có thể dựng giao diện trước bằng dữ liệu giả (mock) ngay sau khi `SON-05` hoàn tất, rồi nối API thật khi task Backend tương ứng đã được merge vào `main`.

---

## 2. Lộ trình thực hiện theo 4 Đợt (Waves)

```text
ĐỢT 1 (Mở đường — Son ưu tiên làm trước)
  SON-01 (JPA/Flyway) ──► SON-02 (Entities nền tảng) ──► SON-03 (Entities nghiệp vụ + Seed data)
                                    │
                                    └──► SON-04 (JWT Security + Login UC01) ──► SON-05 (Khung mẫu FE)

ĐỢT 2 (Cả 5 người chạy song song sau khi có SON-03, SON-04, SON-05)
  - Son:  SON-06 (MinIO), SON-07 (Kafka Notification), SON-08 (RBAC UC06), SON-09 (ĐK/Duyệt DN UC02,04)
  - Hieu: HIEU-01 (Hồ sơ UC03), HIEU-02 (QL Tài khoản UC05), HIEU-03 (CRUD Yêu cầu UC09), HIEU-04 (Tìm/Nhận YC UC11,12)
  - Nam:  NAM-01 (Login UI), NAM-02 (Profile UI), NAM-03 (Duyệt DN UI), NAM-04 (QL Tài khoản UI)
  - Manh: MANH-01 (ĐK DN UI), MANH-02 (DS Yêu cầu UI), MANH-03 (Form Yêu cầu & Mốc UI)
  - Tung: TUNG-01 (Tìm/Nhận YC UI), TUNG-04 (Tạo nhóm & Mời UI)

ĐỢT 3 (Luồng thực hiện bài tập, nộp bài, thảo luận, giám sát)
  - Son:  SON-10 (Giao bài tập UC13), SON-11 (Lập nhóm UC16), SON-12 (Nộp bài UC17), SON-13 (Thảo luận UC15), SON-14 (Log UC07,08), SON-15 (Đồng bộ ĐT UC19)
  - Hieu: HIEU-05 (Nghiệm thu DN UC10), HIEU-06 (Chấm điểm GV UC14)
  - Nam:  NAM-05 (RBAC UI), NAM-06 (Log & Xuất báo cáo UI), NAM-07 (Đồng bộ ĐT UI)
  - Manh: MANH-04 (Xem bài nộp DN UI), MANH-05 (Form Nghiệm thu UI), MANH-06 (Khung thảo luận UI)
  - Tung: TUNG-02 (Giao bài tập UI), TUNG-05 (Phản hồi lời mời nhóm UI), TUNG-06 (Tiến độ & Nộp bài UI)

ĐỢT 4 (Tổng hợp kết quả, xuất bảng điểm & kiểm thử khép kín)
  - Son:  SON-16 (Gia hạn & Xuất điểm Excel UC14), SON-17 (CI Postgres Integration Test), SON-18 (Ghép nối E2E Demo)
  - Hieu: HIEU-07 (API Xem kết quả tổng hợp SV UC18)
  - Manh: MANH-07 (WebSocket thời gian thực & Kiểm duyệt thảo luận UI)
  - Tung: TUNG-03 (Theo dõi & Chấm điểm GV UI), TUNG-07 (Xem kết quả đánh giá SV UI)
```

---

## 3. Ma trận đối chiếu đủ 19 Use Cases (`UC01` → `UC19`)

| Mã UC | Tên ca sử dụng | Task Backend | Task Frontend |
| :---: | :--- | :---: | :---: |
| **UC01** | Đăng nhập | `SON-04` | `NAM-01` |
| **UC02** | Đăng ký tài khoản doanh nghiệp | `SON-06`, `SON-09` | `MANH-01` |
| **UC03** | Quản lý hồ sơ cá nhân | `HIEU-01` | `NAM-02` |
| **UC04** | Xác minh tài khoản doanh nghiệp | `SON-09` | `NAM-03` |
| **UC05** | Quản lý tài khoản người dùng | `HIEU-02` | `NAM-04` |
| **UC06** | Quản lý quyền truy cập (RBAC) | `SON-08` | `NAM-05` |
| **UC07** | Giám sát hoạt động hệ thống | `SON-14` | `NAM-06` |
| **UC08** | Xuất báo cáo nhật ký (CSV/XLSX) | `SON-14` | `NAM-06` |
| **UC09** | Quản lý yêu cầu & Mốc dự án | `HIEU-03` | `MANH-02`, `MANH-03` |
| **UC10** | Đánh giá theo mốc dự án (Doanh nghiệp) | `HIEU-05` | `MANH-04`, `MANH-05` |
| **UC11** | Tìm kiếm yêu cầu | `HIEU-04` | `TUNG-01` |
| **UC12** | Nhận yêu cầu | `HIEU-04` | `TUNG-01` |
| **UC13** | Giao bài tập cho lớp học phần | `SON-10` | `TUNG-02` |
| **UC14** | Theo dõi và Chấm điểm bài nộp (Giảng viên) | `HIEU-06`, `SON-16` | `TUNG-03` |
| **UC15** | Quản lý thảo luận (4 kênh + WebSocket) | `SON-13` | `MANH-06`, `MANH-07` |
| **UC16** | Lập nhóm thực hiện | `SON-11` | `TUNG-04`, `TUNG-05` |
| **UC17** | Cập nhật tiến độ & Nộp sản phẩm theo mốc | `SON-06`, `SON-12` | `TUNG-06` |
| **UC18** | Xem kết quả đánh giá (Sinh viên) | `HIEU-07` | `TUNG-07` |
| **UC19** | Đồng bộ dữ liệu lớp học phần (Mock API) | `SON-15` | `NAM-07` |

---

## 4. Bảng tổng hợp phụ thuộc toàn bộ 46 Task

| Mã Task | Phụ trách | Tóm tắt công việc | Phụ thuộc bắt buộc (đã vào `main`) | Phụ thuộc ghép API thật (cho FE) |
| :---: | :---: | :--- | :---: | :---: |
| `SON-01` | Son | Cấu hình JPA, PostgreSQL, Flyway, chuẩn hóa Response/Exception | Không | — |
| `SON-02` | Son | Migration V1 & Entities: Account, Role/Permission, AuditLog, FileMetadata | `SON-01` | — |
| `SON-03` | Son | Migration V2 & Entities: Requirement/Milestone, Class/AssignmentMilestone/Group, Execution, Discussion, Evaluation + Seed data | `SON-02` | — |
| `SON-04` | Son | Spring Security + JWT + Khóa tạm 15p (lần sai 5) + Hết phiên 60p + API Login/Me (`UC01`) | `SON-02` | — |
| `SON-05` | Son | Khung mẫu FE: API Client, Auth Guard theo 4 vai trò & tích hợp `DashboardShell` | `SON-04` | — |
| `SON-06` | Son | Kết nối MinIO Object Storage & API Upload/Download/SHA-256 (`Services.FileStorage`) | `SON-02`, `SON-04` | — |
| `SON-07` | Son | Cấu hình Kafka Producer/Consumer, Retry/DLQ & Dịch vụ thông báo (`Services.Notification`) | `SON-02` | — |
| `SON-08` | Son | API Ma trận phân quyền RBAC theo vai trò (`UC06`) | `SON-04` | — |
| `SON-09` | Son | API Đăng ký DN & Admin xác minh/từ chối DN (`UC02`, `UC04`) | `SON-04`, `SON-06`, `SON-07` | — |
| `SON-10` | Son | API Giảng viên giao/cập nhật/hủy bài tập lớp học phần (`UC13`) | `SON-03`, `SON-04`, `SON-07` | — |
| `SON-11` | Son | API Sinh viên tạo nhóm, mời, phản hồi, chuyển trưởng nhóm & rời/giải tán nhóm (`UC16`) | `SON-03`, `SON-04`, `SON-07` | — |
| `SON-12` | Son | API Cập nhật tiến độ & Nộp phiên bản sản phẩm qua MinIO (`UC17`) | `SON-03`, `SON-06`, `SON-11` | — |
| `SON-13` | Son | API & WebSocket 4 kênh thảo luận (Kafka + Persist-before-Publish) + kiểm duyệt (`UC15`) | `SON-03`, `SON-04` | — |
| `SON-14` | Son | Ghi AuditLog bất đồng bộ, quản lý sự cố, kết xuất log định kỳ 8h & xuất CSV/XLSX (`UC07`, `UC08`) | `SON-02`, `SON-04` | — |
| `SON-15` | Son | Mock `TrainingSystem` & API đồng bộ snapshot học kỳ/lớp/SV (`UC19`) | `SON-03`, `SON-04` | — |
| `SON-16` | Son | API Gia hạn mốc lớp (`AssignmentMilestone`) & xuất bảng điểm CSV/XLSX (`UC14`) | `SON-03`, `SON-04` | — |
| `SON-17` | Son | Nâng cấp CI chạy Integration Test với PostgreSQL thật | `SON-03`, `SON-04` | — |
| `SON-18` | Son | Ghép cấu hình tổng thể & kiểm thử khép kín toàn luồng E2E | Các task chính hoàn tất | — |
| `HIEU-01` | Hieu | API Xem/cập nhật hồ sơ cá nhân & đổi mật khẩu (`UC03`) | `SON-02`, `SON-04` | — |
| `HIEU-02` | Hieu | API Admin tìm kiếm, sửa, khóa/mở khóa tài khoản (`UC05`) | `SON-02`, `SON-04` | — |
| `HIEU-03` | Hieu | API Doanh nghiệp CRUD yêu cầu & bộ mốc dự án gốc (`UC09`) | `SON-03`, `SON-04` | — |
| `HIEU-04` | Hieu | API Giảng viên tìm kiếm, xem chi tiết & nhận/hủy nhận yêu cầu (`UC11`, `UC12`) | `SON-03`, `SON-04`, `HIEU-03` | — |
| `HIEU-05` | Hieu | API Doanh nghiệp xem bài nộp & lưu nghiệm thu theo mốc (`UC10`) | `SON-03`, `SON-04` | — |
| `HIEU-06` | Hieu | API Giảng viên xem bài nộp, chấm điểm & công bố điểm (`UC14`) | `SON-03`, `SON-04` | — |
| `HIEU-07` | Hieu | API Sinh viên xem kết quả điểm GV & nghiệm thu DN (`UC18`) | `SON-03`, `SON-04`, `HIEU-05`, `HIEU-06` | — |
| `NAM-01` | Nam | Giao diện Đăng nhập chung 4 vai trò (`UC01`) | `SON-05` | `SON-04` |
| `NAM-02` | Nam | Giao diện Quản lý hồ sơ cá nhân & đổi mật khẩu (`UC03`) | `SON-05` | `HIEU-01` |
| `NAM-03` | Nam | Giao diện Admin duyệt/từ chối hồ sơ doanh nghiệp (`UC04`) | `SON-05` | `SON-06`, `SON-09` |
| `NAM-04` | Nam | Giao diện Admin tra cứu & khóa/mở khóa tài khoản (`UC05`) | `SON-05` | `HIEU-02` |
| `NAM-05` | Nam | Giao diện Admin cấu hình ma trận phân quyền RBAC (`UC06`) | `SON-05` | `SON-08` |
| `NAM-06` | Nam | Giao diện Admin giám sát nhật ký, sự cố & xuất file báo cáo (`UC07`, `UC08`) | `SON-05` | `SON-14` |
| `NAM-07` | Nam | Giao diện Admin kích hoạt đồng bộ dữ liệu đào tạo (`UC19`) | `SON-05` | `SON-15` |
| `MANH-01` | Manh | Giao diện Đăng ký tài khoản doanh nghiệp & tải minh chứng (`UC02`) | `SON-05` | `SON-06`, `SON-09` |
| `MANH-02` | Manh | Giao diện Danh sách yêu cầu của DN, lọc & đổi trạng thái (`UC09`) | `SON-05` | `HIEU-03` |
| `MANH-03` | Manh | Biểu mẫu Tạo/Sửa yêu cầu & thiết lập các mốc dự án gốc (`UC09`) | `SON-05`, `MANH-02` | `HIEU-03` |
| `MANH-04` | Manh | Giao diện DN xem danh sách nhóm & tải phiên bản bài nộp (`UC10`) | `SON-05` | `SON-06`, `HIEU-05` |
| `MANH-05` | Manh | Biểu mẫu DN nhập góp ý thực tiễn & chọn trạng thái nghiệm thu (`UC10`) | `MANH-04` | `HIEU-05` |
| `MANH-06` | Manh | Giao diện 4 kênh thảo luận theo vai trò & gửi bình luận (`UC15`) | `SON-05` | `SON-13` |
| `MANH-07` | Manh | Tự động cập nhật thảo luận qua WebSocket & nút kiểm duyệt (`UC15`) | `MANH-06` | `SON-13` |
| `TUNG-01` | Tung | Giao diện GV tìm kiếm yêu cầu công khai & bấm tiếp nhận (`UC11`, `UC12`) | `SON-05` | `HIEU-04` |
| `TUNG-02` | Tung | Giao diện GV chọn lớp, tùy chỉnh mốc & giao bài tập (`UC13`) | `SON-05` | `SON-10` |
| `TUNG-03` | Tung | Giao diện GV theo dõi nhóm, chấm/công bố điểm & xuất Excel (`UC14`) | `SON-05` | `HIEU-06`, `SON-16` |
| `TUNG-04` | Tung | Giao diện SV xem bài tập lớp, tạo nhóm & mời thành viên (`UC16`) | `SON-05` | `SON-11` |
| `TUNG-05` | Tung | Giao diện SV phản hồi lời mời, chuyển trưởng nhóm & rời/giải tán nhóm (`UC16`) | `TUNG-04` | `SON-11` |
| `TUNG-06` | Tung | Giao diện Trưởng nhóm cập nhật % tiến độ & nộp tệp sản phẩm (`UC17`) | `SON-05` | `SON-06`, `SON-12` |
| `TUNG-07` | Tung | Giao diện SV xem bảng điểm GV & kết quả nghiệm thu DN (`UC18`) | `SON-05` | `HIEU-07` |
