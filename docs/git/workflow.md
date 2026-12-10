# 3. Quy trình làm việc theo từng trường hợp

Tài liệu này hướng dẫn cách xử lý **đúng chuẩn** cho 5 tình huống thực tế gặp thường xuyên nhất khi làm việc nhóm.

---

## Trường hợp 1: Được giao 1 task MỚI hoàn toàn

Luôn bắt đầu từ nhánh `main` mới nhất trước khi tạo nhánh mới:

```bash
# 1. Về main và kéo code mới nhất của nhóm
git checkout main
git pull origin main

# 2. Tạo nhánh mới đúng quy tắc 3 cấp
git checkout -b feat/auth/nam-login-ui
```

Sau đó code, tự format/kiểm tra trên máy cá nhân, commit đúng chuẩn và push lên nhánh riêng:

```bash
# Tự format và kiểm tra trước khi commit
# - Frontend: cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build
# - Backend:  cd backend && mvn -B spotless:apply verify

git add <các-file-đã-sửa>
git commit
git push -u origin feat/auth/nam-login-ui
```

---

## Trường hợp 2: Làm tiếp / sửa tiếp task CŨ

Cần phân biệt rõ **task cũ đã được merge vào `main` hay chưa**:

### 2A. Task cũ CHƯA được merge vào `main`
*(VD: hôm qua code mới được 50% nay làm tiếp; hoặc đã mở PR nhưng CI báo đỏ / Lead góp ý sửa lại)*

* **Quy tắc:** **Ở nguyên trên nhánh cũ đó.** Không tạo nhánh mới, không đóng PR cũ để mở PR mới.
* **Cách làm:**
  ```bash
  git checkout feat/auth/nam-login-ui
  # Code sửa tiếp...
  git add <các-file-đã-sửa>
  git commit
  git push
  ```
* Nếu nhánh đó đã có PR đang mở, PR sẽ **tự động cập nhật code mới và tự chạy lại 4 job CI**.

### 2B. Task cũ ĐÃ được merge vào `main` rồi
*(Lead đã bấm `Squash and merge`, nhánh cũ trên GitHub đã bị xóa tự động)*

* **Quy tắc:** **Tuyệt đối không dùng lại nhánh cũ nữa.** Coi như làm 1 task mới hoàn toàn!
* **Cách làm:**
  ```bash
  git checkout main
  git pull origin main
  git branch -d feat/auth/nam-login-ui       # Xóa nhánh cũ trên máy cá nhân cho gọn
  git checkout -b fix/auth/nam-login-error   # Tạo nhánh mới cho việc tiếp theo
  ```

---

## Trường hợp 3: Task của mình cần đợi code đang nằm trên nhánh / PR của người khác

*(VD: Bạn B làm Frontend cần API của Bạn A; code của Bạn A đã push lên nhánh riêng hoặc đã mở PR nhưng **chưa được merge vào `main`**).*

### Nguyên tắc bắt buộc
> **KHÔNG ĐƯỢC tự ý kéo/merge nhánh chưa vào `main` của người khác sang nhánh của mình để làm tiếp.**

**Lý do:**
1. Code trên nhánh của người kia **chưa qua duyệt của Lead**, có thể còn lỗi hoặc sẽ bị sửa đổi cấu trúc lớn.
2. Repo dùng **`Squash and merge`**: khi PR của người kia được gộp vào `main`, toàn bộ lịch sử commit của họ biến thành **1 commit mới hoàn toàn**. Nếu bạn từng merge nhánh cũ của họ vào nhánh mình, đến lúc bạn mở PR sẽ sinh ra **xung đột (conflict) rất nặng**.
3. PR của bạn sẽ bị trộn lẫn hàng chục file của người kia, làm Lead không thể review riêng phần việc của bạn.

### 2 cách xử lý đúng (theo thứ tự ưu tiên)

1. **Cách 1 (Ưu tiên hàng đầu — Dùng cho đa số trường hợp): Thống nhất hợp đồng & dùng dữ liệu giả (Mock) để code song song**
   * Ví dụ: Frontend cần API đăng nhập của Backend. Hai bạn thống nhất trước đường dẫn API và định dạng JSON trả về (ghi trong `docs/api/`).
   * Frontend tạo dữ liệu giả (mock data) để làm xong toàn bộ giao diện và kiểm tra dữ liệu đầu vào trước.
   * Ngay khi Backend được Lead merge vào `main` → Frontend kéo `main` mới về nhánh mình và thay mock bằng gọi API thật.
2. **Cách 2 (Khi bắt buộc phải có code nền tảng của người kia mới viết tiếp được): Báo Lead ưu tiên merge phần nền tảng vào `main` trước**
   * Người làm trước tách phần nền tảng cốt lõi (VD: Entity, DTO, khung API) thành 1 PR nhỏ, gọn để Lead ưu tiên review và merge vào `main` sớm.
   * Sau khi PR đó đã nằm trong `main` → bạn cập nhật nhánh của mình từ `main` rồi code tiếp:
     ```bash
     git fetch origin
     git merge origin/main
     ```

*(Mọi trường hợp ngoại lệ cần làm nối tiếp trực tiếp trên nhánh chưa merge đều phải có sự đồng ý và hướng dẫn trực tiếp từ Lead).*

---

## Trường hợp 4: Xử lý khi CI báo đỏ trên PR

1. Mở trang Pull Request trên GitHub → bấm chữ **Details** bên cạnh job bị đỏ (`convention-check`, `frontend-ci`, `backend-ci`, hoặc `docker-ci`).
2. Đọc dòng lỗi ở cuối log:
   * Nếu lỗi `Prettier` ở Frontend → chạy `cd frontend && npm run format`.
   * Nếu lỗi `Spotless` ở Backend → chạy `cd backend && mvn spotless:apply`.
   * Nếu lỗi `convention-check` (sai tên nhánh) → đổi tên nhánh đúng chuẩn rồi mở PR mới từ nhánh đã đổi tên.
   * Nếu lỗi lint / typecheck / test / build → sửa code trên đúng nhánh hiện tại.
3. Chạy kiểm tra lại trên máy cá nhân cho đến khi pass hết → `git add` → `git commit` → `git push` (PR tự cập nhật và chạy lại CI).

---

## Trường hợp 5: Xử lý khi PR báo Conflict với `main`

Khi một thành viên khác vừa merge code sửa cùng file với bạn vào `main`, GitHub sẽ báo nhánh bạn có conflict. Cách xử lý sạch sẽ:

```bash
# Đứng tại nhánh riêng của bạn
git fetch origin
git merge origin/main
```

1. Mở VS Code → các file bị conflict sẽ được đánh dấu rõ ràng (chọn giữ phần phù hợp hoặc gộp cả hai).
2. Chạy lại kiểm tra build/test ở máy cá nhân để chắc chắn không làm hỏng tính năng của ai.
3. Commit kết quả giải quyết conflict và push lên lại nhánh của bạn:
   ```bash
   git add .
   git commit
   git push
   ```
*(Nếu không chắc nên giữ đoạn code nào khi conflict, tuyệt đối không xóa bừa — hãy nhắn người sửa chung file đó hoặc Lead để chốt cùng).*
