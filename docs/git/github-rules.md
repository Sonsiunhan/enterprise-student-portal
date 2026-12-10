# 1. Các quy tắc đã cấu hình cứng trên GitHub

Repository này đã kích hoạt các cơ chế bảo vệ tự động trên GitHub để đảm bảo nhánh `main` luôn chạy được và không bao giờ bị mất lịch sử.

## Các luật bảo vệ nhánh `main` (Branch Ruleset)

1. **Cấm push trực tiếp vào `main`:**
   * Mọi thay đổi bắt buộc phải đi qua **Pull Request (PR)**.
   * Nếu bạn vô tình chạy `git push origin main`, GitHub sẽ tự động từ chối.
2. **Cấm Force Push và cấm xóa nhánh `main`:**
   * Các lệnh ghi đè lịch sử (`git push --force`, `git push -f`) lên `main` bị chặn tuyệt đối.
3. **Bắt buộc nhánh phải cập nhật theo `main` mới nhất trước khi merge:**
   * Nếu `main` vừa có thay đổi mới, PR cần kéo `main` vào trước để đảm bảo code mới không phá vỡ code của thành viên khác.
4. **Bắt buộc Lead duyệt (Code Owner Approval):**
   * Mọi PR đều cần tối thiểu **1 lượt Approve** từ `@Sonsiunhan` (cấu hình trong `.github/CODEOWNERS`).
   * Nếu bạn đẩy thêm commit mới sau khi đã được duyệt, lượt duyệt cũ tự động hủy và cần duyệt lại.
5. **Chỉ dùng `Squash and merge` & tự động xóa nhánh cũ:**
   * Khi Lead gộp PR vào `main`, toàn bộ các commit trên nhánh phụ được gom thành **1 commit duy nhất** sạch sẽ trên `main`.
   * Nhánh phụ trên GitHub sẽ được tự động xóa ngay sau khi merge.
6. **Chống lộ thông tin nhạy cảm (Secret Protection & Push Protection):**
   * GitHub tự động chặn lệnh `push` nếu phát hiện mật khẩu, API key hoặc token nằm trong code.
   * **Tuyệt đối không** commit file `.env`, `.env.local` hoặc bất kỳ tệp chứa thông tin đăng nhập thật nào.

## 4 kiểm tra CI bắt buộc trên mỗi Pull Request

Mỗi khi mở hoặc cập nhật PR vào `main`, GitHub Actions (`.github/workflows/ci.yml`) sẽ chạy song song **4 job bắt buộc** — nếu bất kỳ job nào báo đỏ, nút Merge sẽ bị khóa:

| Tên job CI | Phạm vi kiểm tra | Bắt những lỗi nào? |
| :--- | :--- | :--- |
| `convention-check` | Tên nhánh PR | Sai quy tắc 3 cấp, dùng nhánh 2 cấp (`feat/auth`), chữ hoa, dấu tiếng Việt hoặc ký tự lạ |
| `frontend-ci` | Thư mục `frontend/` | Lỗi format (`Prettier`), lỗi `ESLint`, lỗi kiểu `TypeScript`, lỗi unit test (`Vitest`), lỗi đóng gói `next build` |
| `backend-ci` | Thư mục `backend/` | Lỗi format (`Spotless`), lỗi biên dịch Java 21, lỗi `JUnit` / `SpringBootTest`, lỗi đóng gói `.jar` |
| `docker-ci` | `frontend/Dockerfile` & `backend/Dockerfile` | Lỗi đóng gói Docker image triển khai lên server |

## Quét lỗ hổng thư viện tự động (Dependabot Security Updates)

* Dự án chỉ bật **Dependabot alerts** và **Dependabot security updates** trong cài đặt bảo mật của GitHub (không bật nâng cấp phiên bản định kỳ để tránh làm rối danh sách Pull Request).
* Bot chỉ tự động mở PR khi phát hiện **lỗ hổng bảo mật thực sự** trong thư viện; Lead sẽ xem xét và xử lý riêng các PR này.
