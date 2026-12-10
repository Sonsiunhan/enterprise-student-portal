# 2. Quy tắc đặt tên nhánh & Viết Commit Message

## Phần A: Quy tắc đặt tên nhánh

### Cấu trúc bắt buộc
```text
<loại-việc>/<tính-năng-lớn>/<tên-người>-<phần-việc-nhỏ>
```
*(Nếu tính năng gọn, không cần chia thành các phần việc nhỏ hơn: chỉ cần đặt đến `<loại-việc>/<tính-năng-lớn>/<tên-người>`, ví dụ `feat/auth/son`)*

### Quy ước bắt buộc
* Chỉ dùng **chữ thường không dấu**, chữ số và dấu gạch ngang `-` (`kebab-case`).
* **Không** tạo nhánh 2 cấp trùng tiền tố (VD: cấm tạo nhánh `feat/auth` vì Git dùng `feat/auth/` làm thư mục chứa các nhánh con như `feat/auth/son` hoặc `feat/auth/son-login-api`).
* Tên nhánh sẽ được job **`convention-check`** trong CI tự động kiểm tra trên mọi PR.

### Bảng `<loại-việc>` chuẩn

| Loại việc | Ý nghĩa / Tác động | Ví dụ tên nhánh |
| :--- | :--- | :--- |
| `feat` | Thêm tính năng nghiệp vụ mới | `feat/auth/son-login-api` |
| `fix` | Sửa lỗi (bug) phát sinh | `fix/milestone/tung-score-validation` |
| `refactor` | Tái cấu trúc / dọn dẹp code (không đổi nghiệp vụ) | `refactor/auth/son-token-service` |
| `style` | Sửa giao diện (UI/CSS) hoặc format (không đổi logic) | `style/dashboard/nam-sidebar-layout` |
| `docs` | Thêm hoặc cập nhật tài liệu, sơ đồ, đặc tả API | `docs/architecture/hieu-update-erd` |
| `test` | Thêm hoặc sửa Unit / Integration test | `test/enterprise/manh-verify-api` |
| `chore` | Cấu hình dự án, thư viện, Docker, môi trường | `chore/setup/son-project-skeleton` |
| `ci` | Thay đổi quy trình CI/CD (GitHub Actions) | `ci/upgrade/son-level3-foundation` |
| `perf` | Tối ưu hiệu năng (truy vấn DB, caching, tốc độ tải) | `perf/requirement/son-search-index` |
| `hotfix` | Vá lỗi khẩn cấp trên bản chính | `hotfix/auth/son-jwt-expiration` |

---

## Phần B: Quy tắc viết Commit Message

### Cấu trúc 2 phần (Tiếng Anh phổ thông)
```text
[<Name>] <type>(<scope>): <short summary in plain English>

Details:
- <what changed 1>
- <what changed 2>
```

### Quy định bắt buộc
1. **Viết 100% bằng tiếng Anh phổ thông, ngắn gọn, dễ đọc, dễ hiểu** — tránh dùng từ tiếng Anh hàn lâm hoặc phức tạp không phù hợp ngữ cảnh.
2. `<Name>` viết không dấu (VD: `[Son]`, `[Hieu]`, `[Nam]`, `[Manh]`, `[Tung]`).
3. `<type>` dùng chung bảng 10 loại ở Phần A; `<scope>` là tên phân hệ/mảng thay đổi (VD: `auth`, `requirement`, `milestone`, `frontend`, `backend`, `docker`).
4. Dòng 1 giữ ngắn gọn (**dưới 72 ký tự**), không kết thúc bằng dấu chấm.
5. Bắt buộc cách **1 dòng trống** giữa dòng 1 và dòng `Details:` (theo chuẩn Git để tách tiêu đề và phần chi tiết).
6. Dùng nhất quán nhãn **`Details:`** (số nhiều) dù bên dưới có 1 hay nhiều gạch đầu dòng.
7. **CẤM** viết commit chung chung vô nghĩa: `update`, `last update`, `fix`, `done`, `change code`, `abc`.

### Bảng động từ tiếng Anh phổ thông nên dùng

| Động từ | Khi nào dùng | Ví dụ |
| :--- | :--- | :--- |
| `add` | Thêm tính năng, file, nút, API mới | `add enterprise login page` |
| `fix` | Sửa lỗi | `fix null error when saving milestone score` |
| `update` | Cập nhật nội dung, giao diện, cấu hình sẵn có | `update sidebar menu items` |
| `remove` | Xóa code, file, thư viện không dùng | `remove unused test files` |
| `check` / `validate` | Thêm kiểm tra dữ liệu đầu vào | `validate email format on register form` |
| `connect` | Kết nối frontend với API / dịch vụ | `connect login form to backend auth api` |
| `move` / `rename` | Di chuyển hoặc đổi tên file/thư mục | `rename milestone controller to match spec` |

### Ví dụ Commit ĐÚNG

```text
[Nam] feat(auth): add enterprise login page

Details:
- Create email and password form with input validation
- Connect to POST /api/v1/auth/login and show error message on wrong password
```

```text
[Tung] fix(milestone): fix missing milestone id when saving score

Details:
- Include milestoneId in frontend submit request
- Check for empty milestoneId in backend controller before saving to database
```

### Cách cài mẫu commit tự động trên máy cá nhân
* **Git CLI / VS Code Terminal:** Chạy 1 lần trong thư mục gốc dự án để Git tự hiện khung `.gitmessage` mỗi khi gõ `git commit`:
  ```bash
  git config commit.template .gitmessage
  ```
* **GitHub Desktop:** Điền dòng 1 vào ô **Summary**, điền phần `Details:` và các gạch đầu dòng vào ô **Description** (GitHub Desktop tự thêm 1 dòng trống ở giữa).
