# Sổ tay làm việc với Git & GitHub

Tài liệu hướng dẫn quy tắc và quy trình làm việc thống nhất cho toàn bộ thành viên trong dự án **Enterprise - Student Portal**.

## 3 khái niệm cần nhớ trước khi bắt đầu

* **`main`** = **Bản chính thức đang chạy ổn định** — đã được khóa cứng, không ai được code hay push trực tiếp lên đây.
* **Nhánh riêng** = **Bàn làm việc cá nhân** — nơi bạn code, lưu nháp, commit và push thoải mái mà không ảnh hưởng đến người khác.
* **Pull Request (PR)** = **Tờ đơn nộp bài** — gửi code lên để hệ thống CI tự động chấm 4 bài kiểm tra và chờ Lead duyệt gộp vào `main`.

## Mục lục tài liệu

| Tài liệu | Nội dung chính |
| :--- | :--- |
| [1. Quy tắc đã cấu hình trên GitHub](./github-rules.md) | Hiểu rõ các luật đã khóa cứng trên repo, 4 job CI tự động và lý do bị chặn thao tác |
| [2. Đặt tên nhánh & Viết Commit](./naming-and-commits.md) | Cấu trúc tên nhánh 3 cấp, bảng 10 loại việc, quy tắc commit tiếng Anh phổ thông kèm `Details:` |
| [3. Quy trình làm việc theo từng trường hợp](./workflow.md) | Cách xử lý task mới, task cũ chưa/đã merge, **task phải chờ code người khác**, xử lý CI đỏ và Conflict |
| [4. Hướng dẫn tạo & theo dõi Pull Request](./pull-request-guide.md) | Khi nào chỉ giữ nhánh riêng, khi nào cần mở PR vào `main`, cách dùng Draft PR và checklist nộp bài |

## Sơ đồ vòng đời một task

```text
[Nhận task mới]
      │
      ▼
Về `main` → Pull code mới nhất → Tạo nhánh mới (<type>/<feature>/<member>-<task>)
      │
      ▼
Code trên nhánh riêng ──(Chưa xong / cuối ngày)──► Commit + Push lên nhánh riêng (lưu nháp)
      │                                                      │
      │◄─────────────(Hôm sau làm tiếp trên đúng nhánh đó)───┘
      │
 (Đã xong & chạy thử OK)
      ▼
Format & Kiểm tra local → Commit tiếng Anh + Details → Push nhánh riêng
      │
      ▼
Mở Pull Request vào `main` (điền theo mẫu PR tự hiện sẵn)
      │
      ├──► Nếu CI báo đỏ / Lead góp ý ──► Sửa tiếp trên ĐÚNG nhánh đó → Commit & Push lại
      │
      └──► Nếu 4 CI xanh + Lead duyệt ──► Lead bấm Squash & Merge vào `main`
                                                │
                                                ▼
                                   Về `main` → Pull → Xóa nhánh cũ → Nhận task mới
```
