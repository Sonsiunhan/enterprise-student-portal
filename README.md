# Enterprise - Student Portal

Hệ thống quản lý yêu cầu giữa **Doanh nghiệp – Sinh viên** (Monorepo gồm Frontend, Backend và hạ tầng phát triển local).

## 1. Cấu trúc thư mục

```text
.
├── .github/
│   ├── workflows/ci.yml           # Tự động kiểm tra Lint, Type-check, Build và Test trên PR
│   ├── CODEOWNERS                 # Quy định Lead duyệt trước khi merge vào main
│   └── PULL_REQUEST_TEMPLATE.md   # Mẫu mô tả Pull Request
├── frontend/                      # Next.js + TypeScript + Tailwind CSS
├── backend/                       # Java 21 + Spring Boot (Maven)
├── docs/                          # Tài liệu đặc tả, thiết kế kiến trúc, API
├── docker-compose.yml             # Hạ tầng local: PostgreSQL, MinIO, Apache Kafka
├── .gitmessage                    # Mẫu commit chuẩn cho Git CLI
└── .env.example                   # Biến môi trường mẫu
```

## 2. Khởi chạy môi trường phát triển (Local)

### Yêu cầu cài đặt
- **Docker Desktop** (để chạy PostgreSQL, MinIO, Kafka)
- **Node.js >= 22** (cho Frontend)
- **JDK 21+** và **Maven 3.9+** (cho Backend)

### Bước 1: Bật hạ tầng (PostgreSQL, MinIO, Kafka)
```bash
cp .env.example .env
docker compose up -d
```
- PostgreSQL: `localhost:5432`
- MinIO API / Console: `localhost:9000` / `http://localhost:9001`
- Apache Kafka: `localhost:9092`

### Bước 2: Chạy Backend (Spring Boot)
```bash
cd backend
mvn spring-boot:run
```
Kiểm tra hoạt động tại: `http://localhost:8080/api/v1/health`

### Bước 3: Chạy Frontend (Next.js)
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```
Mở trình duyệt tại: `http://localhost:3000`

---

## 3. Các quy tắc đã được cấu hình cứng trên GitHub

Repository này đã bật sẵn các luật bảo vệ tự động nhằm đảm bảo nhánh `main` luôn ổn định và không bị mất lịch sử:

1. **Cấm push trực tiếp vào `main`:** Mọi thay đổi bắt buộc phải đi qua **Pull Request (PR)**. Nếu bạn chạy `git push origin main`, GitHub sẽ tự động từ chối.
2. **Cấm Force Push và cấm xóa nhánh `main`:** Các lệnh `git push --force` / `-f` lên `main` bị chặn hoàn toàn.
3. **Bắt buộc CI xanh trước khi Merge:** Khi tạo PR, GitHub Actions tự động chạy 4 bộ kiểm tra: `convention-check` (tên nhánh), `frontend-ci` (Prettier format, lint, typecheck, Vitest unit test, build), `backend-ci` (Spotless format, compile, JUnit test, package) và `docker-ci` (đóng gói Docker image cho FE & BE). Nếu bất kỳ kiểm tra nào báo đỏ, nút Merge sẽ bị khóa.
4. **Bắt buộc có Lead duyệt (Code Owner Approval):** Mọi PR đều cần tối thiểu 1 duyệt từ `@Sonsiunhan`. Nếu bạn đẩy thêm commit mới sau khi đã được duyệt, trạng thái duyệt cũ sẽ tự động hủy và cần duyệt lại.
5. **Chỉ dùng `Squash and merge` & tự xóa nhánh cũ:** Khi PR được gộp vào `main`, toàn bộ thay đổi sẽ gọn thành 1 commit sạch và nhánh phụ trên GitHub được xóa tự động.
6. **Chống lộ thông tin nhạy cảm (Secret & Push Protection):** GitHub sẽ tự chặn lệnh `push` nếu phát hiện mật khẩu, token hoặc API key trong code. Tuyệt đối không commit file `.env`.

---

## 4. Quy tắc đặt tên nhánh

### Cấu trúc bắt buộc
```text
<loại-việc>/<tính-năng-lớn>/<tên-người>-<phần-việc-nhỏ>
```
*(Trường hợp tính năng nhỏ, không cần chia thành các phần việc nhỏ hơn: chỉ cần đặt đến `<loại-việc>/<tính-năng-lớn>/<tên-người>`, ví dụ `feat/auth/son`)*

* Chỉ dùng **chữ thường không dấu**, số và dấu gạch ngang `-` (`kebab-case`).
* Không tạo nhánh 2 cấp trùng tiền tố (VD: không tạo nhánh `feat/auth` vì Git dùng `feat/auth/` làm thư mục chứa các nhánh con như `feat/auth/son` hoặc `feat/auth/son-login-api`).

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
| `ci` | Thay đổi quy trình CI/CD (GitHub Actions) | `ci/workflow/son-add-docker-check` |
| `perf` | Tối ưu hiệu năng (truy vấn DB, caching, tốc độ tải) | `perf/requirement/son-search-index` |
| `hotfix` | Vá lỗi khẩn cấp trên bản chính | `hotfix/auth/son-jwt-expiration` |

---

## 5. Quy tắc viết Commit Message

### Cấu trúc bắt buộc (Tiếng Anh phổ thông)
```text
[<Name>] <type>(<scope>): <short summary in plain English>

Details:
- <what changed 1>
- <what changed 2>
```

> **Lưu ý về cấu trúc và ngôn ngữ:**
> - **Viết 100% bằng tiếng Anh phổ thông, ngắn gọn, dễ đọc, dễ hiểu** — tránh dùng các từ tiếng Anh hàn lâm hoặc phức tạp không phù hợp ngữ cảnh.
> - `<Name>` viết không dấu (VD: `[Son]`, `[Hieu]`, `[Nam]`, `[Manh]`, `[Tung]`).
> - `<type>` dùng chung bảng ở Mục 4; `<scope>` là tên phân hệ/mảng thay đổi (VD: `auth`, `requirement`, `milestone`, `frontend`, `backend`, `docker`).
> - Dòng 1 giữ ngắn gọn (**dưới 72 ký tự**), không kết thúc bằng dấu chấm.
> - Giữa dòng tóm tắt và dòng `Details:` bắt buộc cách **1 dòng trống** để Git và GitHub hiển thị đúng tiêu đề và phần nội dung chi tiết.
> - Dùng nhất quán nhãn **`Details:`** (số nhiều) dù bên dưới có 1 hay nhiều gạch đầu dòng.
> - **CẤM** viết commit chung chung như: `update`, `last update`, `fix`, `done`, `change code`, `abc`.

### Gợi ý động từ tiếng Anh phổ thông nên dùng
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

### Cài mẫu commit tự động cho máy cá nhân
* **Nếu dùng Git CLI / VS Code Terminal:** chạy 1 lần trong thư mục dự án để Git tự hiện khung gợi ý mỗi khi gõ `git commit`:
  ```bash
  git config commit.template .gitmessage
  ```
* **Nếu dùng GitHub Desktop:** điền dòng 1 vào ô **Summary**, điền phần `Details:` và các gạch đầu dòng vào ô **Description** (GitHub Desktop tự thêm 1 dòng trống ở giữa).

---

## 6. Quy trình làm việc với Git và GitHub

### Bước 1: Đồng bộ nhánh `main` trước khi làm việc mới
Luôn cập nhật code mới nhất của nhóm trước khi tạo nhánh:
```bash
git checkout main
git pull origin main
```

### Bước 2: Tạo nhánh mới đúng quy tắc
```bash
git checkout -b feat/auth/nam-login-ui
```

### Bước 3: Code, tự kiểm tra local và Commit
Trước khi đẩy code lên GitHub, tự format và chạy thử kiểm tra ngay trên máy để tránh CI báo đỏ:
* Frontend:
  ```bash
  cd frontend
  npm run format
  npm run lint && npm run typecheck && npm run test && npm run build
  ```
* Backend:
  ```bash
  cd backend
  mvn -B spotless:apply verify
  ```

Sau đó commit đúng cấu trúc 2 phần:
```bash
git add <các-file-đã-sửa>
git commit
```
*(Trình soạn thảo sẽ mở khung `.gitmessage` để bạn điền tiêu đề và `Details:`).*

### Bước 4: Push nhánh riêng và tạo Pull Request
```bash
git push -u origin feat/auth/nam-login-ui
```
1. Lên trang GitHub của repo, bấm **Compare & pull request**.
2. Kiểm tra nhánh đích là `main`, điền ngắn gọn nội dung theo mẫu PR có sẵn rồi bấm **Create pull request**.
3. Chờ 4 check **`convention-check`**, **`frontend-ci`**, **`backend-ci`** và **`docker-ci`** chạy xong.

### Bước 5: Xử lý khi gặp sự cố trên PR
* **Nếu CI báo đỏ:** Bấm vào chữ **Details** bên cạnh check bị đỏ để xem dòng lỗi → sửa code ngay trên nhánh hiện tại của bạn → commit mới và `git push` lại (PR sẽ tự động cập nhật và chạy lại CI, **không cần đóng PR tạo lại**).
* **Nếu báo Conflict với `main`:** Kéo code mới nhất từ `main` vào nhánh của bạn để giải quyết xung đột rồi push lại:
  ```bash
  git fetch origin
  git merge origin/main
  # Mở VS Code xử lý các chỗ conflict, sau đó:
  git add .
  git commit
  git push
  ```

### Bước 6: Sau khi PR được Lead duyệt và Merge
Nhánh cũ trên GitHub sẽ tự động bị xóa. Trên máy cá nhân, bạn chỉ cần quay về `main`, kéo code mới nhất và xóa nhánh cũ cho gọn:
```bash
git checkout main
git pull origin main
git branch -d feat/auth/nam-login-ui
```