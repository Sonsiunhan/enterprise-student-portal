# Sơ đồ Điều hướng 4 Vai trò, Bố cục Pill Nav & Phân loại Page vs Modal

Tài liệu này quy định cấu trúc **Thanh điều hướng nổi phía trên (`Floating Top Pill Nav`)** cho từng vai trò và xác định ca sử dụng nào là **Trang riêng (Route Page)** hay **Hộp thoại (Modal / Drawer)** cho toàn bộ **19 Use Cases (`UC01` → `UC19`)**.

---

## 1. Sơ đồ Thanh Menu Pill phía trên theo 4 Vai trò

*(Hồ sơ cá nhân `UC03` được truy cập trực tiếp bằng cách bấm vào chip Avatar tên người dùng ở góc phải thanh Header cho cả 4 vai trò — giúp thanh menu chính luôn gọn 3–5 mục đẹp mắt).*

### A. Không cần đăng nhập (`Auth Layout`)
* `/login` — Đăng nhập hệ thống (`UC01`)
* `/register-enterprise` — Đăng ký tài khoản Doanh nghiệp (`UC02`)

### B. Quản trị viên (`Admin` — 5 mục · Phụ trách: `Nam`)
* Trang mặc định: `/admin/enterprises`
* Các tab trên Pill Nav:
  1. **Xác minh DN** (`/admin/enterprises` — `UC04`)
  2. **Tài khoản** (`/admin/accounts` — `UC05`)
  3. **Phân quyền** (`/admin/permissions` — `UC06`)
  4. **Nhật ký** (`/admin/monitoring` — `UC07`, `UC08`)
  5. **Đồng bộ đào tạo** (`/admin/academic-sync` — `UC19`)

### C. Doanh nghiệp (`Enterprise` — 3 mục cân đối · Phụ trách: `Manh`)
* Trang mặc định: `/enterprise/requirements`
* Các tab trên Pill Nav:
  1. **Yêu cầu dự án** (`/enterprise/requirements` — `UC09`)
  2. **Nghiệm thu** (`/enterprise/acceptances` — `UC10`)
  3. **Thảo luận** (`/discussions` — `UC15`)

### D. Giảng viên (`Lecturer` — 4 mục · Phụ trách: `Tung`)
* Trang mặc định: `/lecturer/requirements`
* Các tab trên Pill Nav:
  1. **Ngân hàng yêu cầu** (`/lecturer/requirements` — `UC11`, `UC12`)
  2. **Bài tập lớp** (`/lecturer/assignments` — `UC13`)
  3. **Chấm điểm** (`/lecturer/grading` — `UC14`)
  4. **Thảo luận** (`/discussions` — `UC15`)

### E. Sinh viên (`Student` — 5 mục · Phụ trách: `Tung`)
* Trang mặc định: `/student/assignments`
* Các tab trên Pill Nav:
  1. **Bài tập** (`/student/assignments` — `UC16`)
  2. **Nhóm của tôi** (`/student/groups` — `UC16`)
  3. **Nộp sản phẩm** (`/student/submissions` — `UC17`)
  4. **Kết quả** (`/student/results` — `UC18`)
  5. **Thảo luận** (`/discussions` — `UC15`)

---

## 2. Bảng chốt Hình thức hiển thị (Cards / Table / Modal) cho 19 Use Cases

| Mã UC | Tên chức năng | Hình thức UI bắt buộc |
| :---: | :--- | :--- |
| **UC01** | Đăng nhập | **Full Page** (`Auth Layout` `/login`) |
| **UC02** | Đăng ký Doanh nghiệp | **Full Page** (`Auth Layout` `/register-enterprise`) |
| **UC03** | Quản lý hồ sơ & mật khẩu | **Full Page** (`/profile` mở từ chip Avatar góc phải Header) |
| **UC04** | Xác minh Doanh nghiệp | **Lưới Thẻ / Bảng DN** + **Modal Xem minh chứng & Duyệt** |
| **UC05** | Quản lý tài khoản | **Bảng gọn** + **Modal Sửa** + **ConfirmDialog Khóa** |
| **UC06** | Phân quyền RBAC | **Bảng ma trận Checkbox** |
| **UC07** | Giám sát hoạt động | **Bảng nhật ký** (`/admin/monitoring`) + **Modal Sự cố** |
| **UC08** | Xuất báo cáo nhật ký | **Nút/Modal chọn CSV/XLSX** ngay trên `/admin/monitoring` |
| **UC09** | Quản lý yêu cầu & Mốc | **Lưới Thẻ Yêu cầu** + **Trang Tạo/Sửa riêng** (`/new`, `/[id]/edit`) |
| **UC10** | Nghiệm thu theo mốc (DN) | **Lưới Thẻ / Danh sách bài nộp** + **Drawer/Modal Nghiệm thu** |
| **UC11** | Tìm kiếm yêu cầu (GV) | **Lưới Thẻ Yêu cầu công khai + Pill lọc** + **Chi tiết yêu cầu** |
| **UC12** | Nhận / Hủy nhận yêu cầu | **ConfirmDialog** đặt ngay trên `UC11` |
| **UC13** | Giao bài tập cho lớp | **Lưới Thẻ Bài tập lớp** + **Form cấu hình giao bài** |
| **UC14** | Theo dõi & Chấm điểm (GV) | **Bảng tiến độ nhóm** + **Modal Chấm điểm / Gia hạn** |
| **UC15** | Quản lý thảo luận | **Trang 2 cột bo tròn** (Danh sách kênh · Khung hội thoại) |
| **UC16** | Lập nhóm thực hiện | **Lưới Thẻ Nhóm & Lời mời** + **Modal Tạo nhóm / Mời bạn** |
| **UC17** | Cập nhật tiến độ & Nộp bài | **Thẻ từng Mốc có thanh tiến độ Aqua Green** + **Modal Nộp bài** |
| **UC18** | Xem kết quả đánh giá (SV) | **Lưới 2 Thẻ đối chiếu theo từng mốc** (Điểm GV & Nghiệm thu DN) |
| **UC19** | Đồng bộ dữ liệu đào tạo | **Thẻ chọn học kỳ + Nút đồng bộ Aqua Green + Thẻ tóm tắt kết quả** |

---

## 3. Khung bố cục chuẩn (Floating Pill Nav + Ocean Banner + Card Grid)

```text
  ╭──────────────────────────────────────────────────────────────────────╮
  │ (ES) EnterprisePortal   [ ● Yêu cầu dự án | Nghiệm thu | Thảo luận ] │ 🔔 (FP)
  ╰──────────────────────────────────────────────────────────────────────╯

  ╭─ Khối Banner Ocean (#134979) ────────────────────────────────────────╮
  │  Yêu cầu dự án                                      (+ Tạo yêu cầu)  │ ◄ Nút Aqua #2FD3A0
  │  (● 06 Yêu cầu)  (● 17 Nhóm thực hiện)  (● 03 Chờ nghiệm thu)        │
  ╰──────────────────────────────────────────────────────────────────────╯

  (Tất cả) (Đang công khai) (Đang thực hiện)        [Tìm yêu cầu...  ] [Thẻ|Bảng]

  ╭─ Thẻ trắng nổi trên nền Ice Blue ╮  ╭─ Thẻ trắng nổi trên nền Ice Blue ╮
  │ [AI & Dữ liệu]    (Đang công khai)│  │ [Ứng dụng Web]   (Đang thực hiện)│
  │ Hệ thống đối soát hóa đơn AI     │  │ Cổng theo dõi thực tập sinh      │
  │ ████████████░░░░  75%            │  │ ████████░░░░░░░░  50%            │
  │ 4 mốc · 4 nhóm        [Mở] [Xóa] │  │ 3 mốc · 3 nhóm        [Mở] [Xóa] │
  ╰──────────────────────────────────╯  ╰──────────────────────────────────╯
```
