# Triển khai Đa tiến trình & Đa node (Multi-Process & Multi-Node)

Cấu hình trong `docker-compose.distributed.yml` hiện thực hóa trực tiếp kiến trúc **Runtime `[9]`** và **Distribution `[10]`** bằng 9 container/tiến trình độc lập trên cùng mạng ảo `portal-net`:

| Node / Tiến trình | Vai trò | Cổng / Địa chỉ |
| :--- | :--- | :--- |
| `nginx` | Reverse Proxy & Load Balancer (Round-Robin + Failover) | `http://localhost:8088` |
| `frontend` | Next.js 16 Standalone Web UI | nội bộ `:3000` (qua Nginx `/`) |
| `backend-api-1` | Stateless REST API + WebSocket Node #1 (Kafka Producer + WS Fan-out) | nội bộ `:8080` (qua Nginx `/api`, `/ws`) |
| `backend-api-2` | Stateless REST API + WebSocket Node #2 (Failover + Cross-node WS) | nội bộ `:8080` (qua Nginx `/api`, `/ws`) |
| `notification-worker` | Tiến trình Worker tách riêng chỉ tiêu thụ `notification.events` & gửi SMTP/Retry | tiến trình nền độc lập |
| `sync-audit-worker` | Tiến trình Worker tách riêng chỉ tiêu thụ `academic.sync.jobs` & xuất AuditLog định kỳ | tiến trình nền độc lập |
| `postgres` | PostgreSQL 16 dùng chung | nội bộ `:5432` |
| `minio` | MinIO S3 Object Storage dùng chung (Presigned URL cho trình duyệt) | `http://localhost:9000` (Console `:9001`) |
| `kafka` | Apache Kafka 3.9 Event Bus (3 partitions) | nội bộ `kafka:29092` |

## 1. Khởi chạy toàn bộ cụm (1 máy local hoặc 1 VPS từ Git)

> Lưu ý: Nếu đang chạy stack dev (`docker-compose.yml`), hãy dừng stack dev trước để tránh trùng cổng `9000/9001` của MinIO:
> `docker compose down`

```bash
docker compose -f docker-compose.distributed.yml up -d --build
```

Mở trình duyệt tại: **`http://localhost:8088`**

## 2. Kịch bản kiểm chứng Đa node & Đa tiến trình khi bảo vệ đồ án

### a) Kiểm chứng Cân bằng tải (Round-Robin Load Balancing) giữa 2 Node Backend
Gọi liên tiếp `/actuator/info` qua Nginx — kết quả sẽ luân phiên giữa `backend-api-1` và `backend-api-2` cùng header `X-Served-By`:

```bash
for i in 1 2 3 4; do
  curl -s -D - http://localhost:8088/actuator/info | grep -E "X-Served-By|backend-api"
done
```

### b) Kiểm chứng Chịu lỗi tự động (Failover) khi 1 Node gặp sự cố
```bash
docker stop portal-backend-api-1
# Hệ thống tại http://localhost:8088 vẫn hoạt động bình thường qua backend-api-2!
curl -s http://localhost:8088/actuator/info
docker start portal-backend-api-1
```

### c) Kiểm chứng Tách tiến trình Worker qua Kafka
- Thực hiện duyệt doanh nghiệp hoặc công bố điểm trên giao diện web (xử lý bởi `backend-api-1` hoặc `backend-api-2`).
- Quan sát log xử lý gửi thông báo & email chạy ở tiến trình tách biệt `portal-notification-worker`:
```bash
docker logs -f portal-notification-worker
```
- Quan sát log đồng bộ đào tạo & xuất báo cáo định kỳ chạy ở tiến trình tách biệt `portal-sync-audit-worker`:
```bash
docker logs -f portal-sync-audit-worker
```

## 3. Deploy lên VPS Online từ Git
Trên VPS Ubuntu/Debian đã cài Docker & Docker Compose:
```bash
git clone <repo-url>
cd enterprise-student-portal
cp .env.example .env
# Cập nhật MINIO_PUBLIC_ENDPOINT=http://<IP-hoac-Domain-VPS>:9000
# Cập nhật NEXT_PUBLIC_API_URL=http://<IP-hoac-Domain-VPS>:8088/api/v1
# Cập nhật CORS_ALLOWED_ORIGINS=http://<IP-hoac-Domain-VPS>:8088
docker compose -f docker-compose.distributed.yml up -d --build
```
