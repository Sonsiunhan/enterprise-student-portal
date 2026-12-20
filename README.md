# Enterprise - Student Portal

Hệ thống quản lý yêu cầu giữa **Doanh nghiệp – Sinh viên** (Monorepo gồm Frontend, Backend và hạ tầng phát triển local).

## 1. Cấu trúc thư mục

```text
.
├── .github/
│   ├── workflows/ci.yml           # CI tự động (branch check, FE, BE, Docker)
│   ├── CODEOWNERS                 # Quy định Lead duyệt trước khi merge vào main
│   └── PULL_REQUEST_TEMPLATE.md   # Mẫu mô tả Pull Request
├── frontend/                      # Next.js + TypeScript + Tailwind CSS + Vitest + Prettier
├── backend/                       # Java 21 + Spring Boot (Maven + Spotless + JUnit)
├── docs/
│   ├── work-assignment/           # Bảng phân công 46 task & phụ thuộc cho 5 thành viên
│   ├── ui-ux/                     # Quy chuẩn UI/UX, Bảng màu 60-30-10 & Sitemap 4 vai trò
│   ├── git/                       # Sổ tay quy tắc & quy trình làm việc với Git/GitHub
│   └── README.md                  # Chỉ mục tài liệu dự án
├── docker-compose.yml             # Hạ tầng local: PostgreSQL, MinIO, Apache Kafka
├── .gitmessage                    # Mẫu commit chuẩn cho Git CLI
└── .env.example                   # Biến môi trường mẫu
```

## 2. Khởi chạy môi trường phát triển (Local)

### Yêu cầu cài đặt
- **Docker Desktop** (PostgreSQL, MinIO, Apache Kafka)
- **Node.js >= 22** (Frontend)
- **JDK 21+** và **Maven 3.9+** (Backend)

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

### Chạy trọn bộ Full-stack Demo (5 services qua Docker Compose)
```bash
cp .env.example .env
docker compose --profile fullstack up -d --build
./scripts/smoke-e2e.sh
```
- Lệnh `docker compose up -d` vẫn giữ nguyên 3 service hạ tầng cho dev chạy IDE cục bộ.
- Lệnh `docker compose --profile fullstack down` dùng để tắt toàn bộ 5 container sau khi demo.

### Kiểm tra nhanh trước khi tạo Pull Request
- **Frontend:** `cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build`
- **Backend:** `cd backend && mvn -B spotless:apply verify`

---

## 3. Quy tắc & Quy trình làm việc với Git / GitHub

> **4 nguyên tắc bắt buộc:**
> - **KHÔNG** push trực tiếp hoặc `force push` lên `main`.
> - **KHÔNG** tự ý kéo/merge nhánh chưa vào `main` của người khác sang nhánh mình.
> - **KHÔNG** commit file `.env`, mật khẩu, API key hoặc thư mục build.
> - Mọi nhánh và commit phải tuân theo quy chuẩn của dự án và vượt qua đủ 4 kiểm tra CI.

Toàn bộ hướng dẫn chi tiết đã được tách gọn trong thư mục **[`docs/git/`](./docs/git/README.md)**:

* **[Tổng quan & Sơ đồ vòng đời task](./docs/git/README.md)**
* **[Các quy tắc đã khóa cứng trên GitHub & 4 job CI](./docs/git/github-rules.md)**
* **[Quy tắc đặt tên nhánh 3 cấp & Commit tiếng Anh (`Details:`)](./docs/git/naming-and-commits.md)**
* **[Quy trình làm việc: task mới, task cũ, chờ code người khác, xử lý lỗi & Conflict](./docs/git/workflow.md)**
* **[Khi nào giữ nhánh riêng vs mở PR & Hướng dẫn tạo Pull Request](./docs/git/pull-request-guide.md)**

---

## 4. Phân công công việc & Phụ thuộc Task

Kế hoạch chia nhỏ **46 task code** (phủ đủ 19/19 Use Cases) và sơ đồ phụ thuộc chi tiết giữa các thành viên nằm tại **[`docs/work-assignment/`](./docs/work-assignment/README.md)**:

* **[Tổng quan 4 đợt triển khai, Ma trận 19 Use Cases & Bảng phụ thuộc 46 Task](./docs/work-assignment/README.md)**
* **[Son — Hạ tầng, Core Backend & Khung mẫu Frontend (`SON-01` → `SON-18`)](./docs/work-assignment/son.md)**
* **[Hieu — Backend CRUD & Tra cứu nghiệp vụ (`HIEU-01` → `HIEU-07`)](./docs/work-assignment/hieu.md)**
* **[Nam — Frontend Đăng nhập, Hồ sơ & Quản trị viên (`NAM-01` → `NAM-07`)](./docs/work-assignment/nam.md)**
* **[Manh — Frontend Doanh nghiệp & Thảo luận (`MANH-01` → `MANH-07`)](./docs/work-assignment/manh.md)**
* **[Tung — Frontend Giảng viên & Sinh viên (`TUNG-01` → `TUNG-07`)](./docs/work-assignment/tung.md)**

---

## 5. Quy chuẩn UI/UX & Trang mẫu trực quan

Toàn bộ quy định giao diện (Light Mode 100%, Bảng màu `60–30–10`, Từ điển trạng thái Tiếng Việt, Sitemap 4 vai trò, phân loại Page vs Modal) nằm tại **[`docs/ui-ux/`](./docs/ui-ux/README.md)**:

* **[Hệ thống Design Tokens `60–30–10`, Từ điển `StatusBadge` & 4 Trạng thái UX](./docs/ui-ux/README.md)**
* **[Sơ đồ Menu 4 vai trò, Page vs Modal cho 19 Use Cases & Wireframe mẫu](./docs/ui-ux/sitemap-and-layouts.md)**
* **Xem trang mẫu sống trên trình duyệt:** Chạy `cd frontend && npm run dev` và truy cập **`http://localhost:3000/ui-preview`**