# Quy chuẩn Thiết kế Giao diện & Trải nghiệm người dùng (UI/UX Design System)

Tài liệu này quy định thống nhất giao diện cho **3 thành viên Frontend (`Nam`, `Manh`, `Tung`)** theo hướng hiện đại, tươi sáng, tự giải thích và không dùng Sidebar dọc cứng nhắc.

> **Trang mẫu trực quan:** Chạy `cd frontend && npm run dev` rồi mở **`http://localhost:3000/ui-preview`** (bấm nút `⚙ Đổi vai trò / trạng thái` ở góc dưới phải để xem thanh Pill Nav tự co giãn cho cả 3–5 mục menu và chuyển đổi giữa Lưới Thẻ / Bảng gọn / Biểu mẫu).

---

## 1. 5 Nguyên tắc cốt lõi (BẮT BUỘC TUÂN THỦ)

1. **Bố cục Thanh điều hướng nổi dạng Pill (`Floating Top Pill Nav`) — Không dùng Sidebar dọc:**
   * Vì mỗi vai trò chỉ có **3 đến 5 mục điều hướng**, hệ thống dùng **Thanh Pill nổi căn giữa ở phía trên** (`DashboardShell`) để luôn cân đối tự nhiên, không tạo mảng trống chết như Sidebar dọc kiểu cũ, đồng thời giải phóng toàn bộ chiều ngang cho lưới thẻ dự án.
2. **Giao diện tự giải thích — Cấm chèn chữ chú thích xám dài dòng:**
   * Không viết các câu giải thích mờ màu xám dưới tiêu đề trang, tiêu đề bảng hay dưới từng ô nhập liệu.
   * Nhãn nút và tiêu đề ngắn gọn, nhìn là hiểu ngay (`+ Tạo yêu cầu`, `Giao bài tập`, `Công bố điểm`). Chỉ dùng `tooltip` khi rê chuột nếu thực sự cần.
3. **Ưu tiên Lưới Thẻ (`Card Grid`) cho đối tượng dự án & Bảng gọn (`Table`) cho dữ liệu quản trị:**
   * Yêu cầu dự án, Bài tập lớp, Nhóm sinh viên, Kết quả đánh giá ưu tiên hiển thị dạng **Thẻ trực quan** có tag màu lĩnh vực + thanh tiến độ `Aqua Green`.
   * Danh sách Tài khoản, Phân quyền, Nhật ký hệ thống hiển thị dạng **Bảng bo tròn** tối đa 4–6 cột cốt lõi.
4. **Chỉ làm Light Mode & 100% Tiếng Việt ngắn gọn trên UI:** Không viết class `dark:...`, không để lọt mã enum tiếng Anh từ Backend ra màn hình.
5. **Tái sử dụng bộ Component chung (`frontend/src/components/ui/`) và biến màu ngữ nghĩa.**

---

## 2. Hệ thống Phối màu `60 – 30 – 10`: `Ice Blue · Ocean · Aqua Green`

Toàn bộ mã màu được trích xuất chính xác và khai báo tại **1 nơi duy nhất** là `:root` trong [`frontend/src/app/globals.css`](../../frontend/src/app/globals.css):

| Tỷ lệ | Tên màu gốc | Biến CSS / Class Tailwind | Mã Hex | Vai trò sử dụng |
| :--- | :--- | :--- | :---: | :--- |
| **60% Main** | **Ice Blue** | `bg-background` (`--background`) | `#E6F0FA` | Nền trang xanh băng thoáng mát, tạo độ nổi cho thẻ trắng |
| | | `bg-surface` (`--surface`) | `#FFFFFF` | Mặt thẻ dự án, bảng dữ liệu, thanh Pill Nav nổi |
| | | `bg-surface-muted` (`--surface-muted`) | `#EFF6FC` | Nền tiêu đề bảng và vùng lọc phụ |
| **30% Second** | **Ocean** | `bg-ocean` (`--ocean`) | `#134979` | Khối Hero đầu trang, mục menu đang chọn, nút phụ `ocean` |
| | | `text-ocean-dark` / `text-foreground` | `#0E3558` | Chữ tiêu đề thẻ và dữ liệu chính sắc nét |
| | | `text-muted` (`--muted`) | `#527391` | Chữ phụ (ngày tháng, số mốc) |
| | | `border-border` (`--border`) | `#CFE0F0` | Viền băng mảnh cho thẻ và ô nhập |
| **10% Accent** | **Aqua Green** | `bg-primary` (`--primary`) | `#2FD3A0` | Nút hành động chính phát sáng (*+ Tạo mới, Lưu*), thanh `%` tiến độ, chấm active |
| | | `text-primary-foreground` | `#062B21` | Chữ xanh đen đậm trên nền nút `#2FD3A0` (đảm bảo tương phản cao) |
| | | `bg-primary-soft` (`--primary-soft`) | `#DCFAF0` | Nền tag nổi bật |

### Từ điển Nhãn trạng thái (`StatusBadge`)

| Nhóm màu | Mã Enum từ Backend | Nhãn Tiếng Việt |
| :--- | :--- | :--- |
| 🟡 **Vàng (`amber`)** | `PENDING_VERIFICATION` / `DRAFT` / `IN_PROGRESS` / `INVITATION_PENDING` / `GRADE_DRAFT` | Chờ xác minh / Bản nháp / Đang thực hiện / Chờ phản hồi / Chưa công bố điểm |
| 🟢 **Xanh lá (`emerald`)** | `VERIFIED` / `ACTIVE` / `PUBLISHED` / `RECEIVED` / `APPROVED` / `GRADE_PUBLISHED` | Đã xác minh / Đang hoạt động / Đang công khai / Đã tiếp nhận / Đạt nghiệm thu / Đã công bố điểm |
| 🔵 **Xanh lam (`sky`)** | `NEED_MORE_INFO` / `NEEDS_REVISION` / `SUBMITTED` | Yêu cầu bổ sung / Cần chỉnh sửa / Đã nộp bài |
| 🔴 **Đỏ (`red`)** | `REJECTED` / `LOCKED` / `CLOSED` / `OVERDUE` | Từ chối / Đã khóa / Đã đóng / Quá hạn |

---

## 3. Bộ Component dùng chung (`frontend/src/components/ui/`)

* [`dashboard-shell.tsx`](../../frontend/src/components/layout/dashboard-shell.tsx) — `<DashboardShell role="ENTERPRISE">...</DashboardShell>` (Thanh Floating Pill Top Nav + Khung nền Ice Blue)
* [`page-header.tsx`](../../frontend/src/components/ui/page-header.tsx) — `<PageHeader title="Yêu cầu dự án" stats={[...]} actions={<Button>+ Tạo yêu cầu</Button>} />` (Khối Banner `Ocean` kèm chỉ số gọn & nút `Aqua Green`)
* [`button.tsx`](../../frontend/src/components/ui/button.tsx) — `<Button variant="primary | ocean | secondary | outline | ghost | danger" loading={isSaving}>Lưu</Button>` (Bo tròn dạng Pill `rounded-full`)
* [`card.tsx`](../../frontend/src/components/ui/card.tsx) — `<Card>`, `<CardHeader>`, `<CardContent>`
* [`form-field.tsx`](../../frontend/src/components/ui/form-field.tsx) — `<InputField>`, `<SelectField>`, `<TextareaField>`
* [`status-badge.tsx`](../../frontend/src/components/ui/status-badge.tsx) — `<StatusBadge status="PUBLISHED" />`
* [`progress-bar.tsx`](../../frontend/src/components/ui/progress-bar.tsx) — `<ProgressBar value={75} />`
* [`empty-state.tsx`](../../frontend/src/components/ui/empty-state.tsx) & [`confirm-dialog.tsx`](../../frontend/src/components/ui/confirm-dialog.tsx)

---

## 4. Checklist 4 Trạng thái UX bắt buộc trước khi gửi PR

- [ ] **Loading:** Đang tải hiện khung `Skeleton` màu `bg-ocean-soft`; nút Submit truyền `loading={true}` chống bấm đúp.
- [ ] **Empty:** Danh sách rỗng hiện `<EmptyState />` ngắn gọn kèm nút hành động chính.
- [ ] **Validation:** Báo lỗi đỏ ngắn gọn ngay dưới ô nhập sai (`error="..."`).
- [ ] **Confirm:** Mọi thao tác xóa / khóa / từ chối / hủy / công bố điểm bật `<ConfirmDialog />`.

---

## 5. Hướng dẫn 3 thành viên FE (`Nam`, `Manh`, `Tung`) sử dụng Trang mẫu `/ui-preview`

1. **Không sửa đè trực tiếp vào `frontend/src/app/ui-preview/page.tsx`:**
   * Trang `/ui-preview` là bản tham chiếu cố định để cả nhóm đối chiếu bất cứ lúc nào.
   * Mỗi thành viên tạo file `page.tsx` mới trong **đúng thư mục route được phân công** (`/admin/*` cho `Nam`, `/enterprise/*` & `/discussions` cho `Manh`, `/lecturer/*` & `/student/*` cho `Tung`).
2. **Những gì phải `import` trực tiếp (tuyệt đối không viết lại CSS thủ công):**
   * Khung trang và Banner đầu trang: `DashboardShell` (`@/components/layout/dashboard-shell`), `PageHeader` (`@/components/ui/page-header`).
   * Các phần tử UI chuẩn trong `@/components/ui/*`: `Button`, `Card`, `CardHeader`, `CardContent`, `InputField`, `SelectField`, `TextareaField`, `StatusBadge`, `ProgressBar`, `EmptyState`, `ConfirmDialog`.
3. **Những gì được `copy` khung lắp ghép từ `ui-preview/page.tsx` sang trang riêng:**
   * Cần màn hình **Lưới thẻ** → copy bố cục lưới `grid gap-4 sm:grid-cols-2 lg:grid-cols-3` + thanh Pill lọc rồi thay dữ liệu.
   * Cần màn hình **Bảng quản trị** → copy khối `<Card>` chứa `<table>` ở chế độ `TABLE` rồi thay các cột dữ liệu.
   * Cần màn hình **Biểu mẫu Tạo/Sửa** → copy khối `<Card className="mx-auto max-w-2xl">` ở chế độ `FORM` rồi thay các trường `<InputField />`.
   * **Lưu ý:** Không copy khối nút nổi `⚙ Đổi vai trò / trạng thái` ở cuối `ui-preview/page.tsx` sang các trang nghiệp vụ thật.
