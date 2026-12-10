# 4. Hướng dẫn tạo & theo dõi Pull Request (PR)

## Khi nào chỉ làm trên nhánh riêng vs Khi nào cần mở PR vào `main`?

| Tình huống | Chỉ làm trên nhánh riêng (`commit` & `push`) | Mở Pull Request (PR) vào `main` |
| :--- | :---: | :---: |
| Đang code dở cuối ngày, muốn push lên GitHub để lưu dự phòng khỏi mất bài | ✅ *(thoải mái push, không ảnh hưởng `main`)* | ❌ Chưa mở |
| Code còn lỗi biên dịch / chưa chạy thử được trên máy cá nhân | ✅ Tiếp tục sửa trên nhánh riêng | ❌ Chưa mở |
| Đang thử nghiệm ý tưởng, chưa chắc chắn dùng | ✅ | ❌ Chưa mở |
| Đã xong trọn vẹn 1 đầu việc chạy được (VD: xong 1 màn hình, 1 API, hoặc 1 lỗi) | — | ✅ **Mở PR ngay** |
| Code mình đã xong và thành viên khác đang cần dùng (VD: BE xong API để FE ghép) | — | ✅ **Mở PR ngay** |
| Đã tự chạy format + lint + test + build trên máy không lỗi | — | ✅ **Mở PR ngay** |

### Nguyên tắc kích thước & thời điểm mở PR
* **Mỗi PR = 1 việc rõ ràng, gọn nhẹ (nên hoàn thành trong 1–3 ngày):** Tránh "om" code trên nhánh riêng cả tuần rồi mở 1 PR khổng lồ sửa hàng chục file vì rất dễ conflict và Lead không review kỹ được.
* **Muốn nhờ Lead xem code sớm khi chưa xong hẳn?** Hãy chọn **Create draft pull request** (bấm mũi tên nhỏ cạnh nút xanh `Create pull request`). Draft PR cho phép mọi người xem code và bình luận nhưng báo rõ là bản nháp, chưa merge. Khi làm xong, bấm **Ready for review**.

---

## Các bước tạo Pull Request chuẩn

1. **Chạy kiểm tra lần cuối trên máy cá nhân** và push nhánh riêng lên GitHub:
   ```bash
   git push -u origin <ten-nhanh-cua-ban>
   ```
2. **Mở trang tạo PR trên GitHub:**
   * Lên trang chủ repository → bấm nút vàng **Compare & pull request** (hoặc vào tab **Pull requests → New pull request**).
   * Kiểm tra kỹ hướng gộp: **`base: main` ← `compare: <ten-nhanh-cua-ban>`**.
3. **Điền tiêu đề & nội dung PR:**
   * **Tiêu đề PR:** Viết bằng tiếng Anh phổ thông ngắn gọn (giống dòng 1 commit), ví dụ: `[Nam] feat(auth): add enterprise login page`.
   * **Nội dung PR:** Hệ thống sẽ tự điền sẵn mẫu từ `.github/PULL_REQUEST_TEMPLATE.md` — hãy điền ngắn gọn:
     * Tính năng / lỗi đã xử lý & phạm vi ảnh hưởng.
     * Dán ảnh chụp màn hình giao diện hoặc kết quả gọi API (nếu có) để Lead review nhanh hơn.
     * Tick đủ các ô trong checklist.
4. **Bấm `Create pull request`** và theo dõi:
   * Đợi 4 check CI (`convention-check`, `frontend-ci`, `backend-ci`, `docker-ci`) chạy xong (~30–60 giây).
   * Nếu có check báo đỏ → xem [Trường hợp 4 trong workflow.md](./workflow.md#trường-hợp-4-xử-lý-khi-ci-báo-đỏ-trên-pr).
   * Khi cả 4 check đều xanh → báo Lead vào review và bấm **Squash and merge**.
5. **Dọn nhánh trên máy sau khi PR được Merge:**
   ```bash
   git checkout main
   git pull origin main
   git branch -d <ten-nhanh-cu>
   ```
