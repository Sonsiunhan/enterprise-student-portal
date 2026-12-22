# API đánh giá theo mốc

Các đường dẫn dưới đây dùng tiền tố `/api/v1` và yêu cầu `Authorization: Bearer <accessToken>`. Đọc kết quả thành công từ trường `data` của `ApiResponse`. Các lệnh POST nhận JSON.

## Doanh nghiệp · UC10

* `GET /enterprise/milestones/{milestoneId}/submissions` nhận ID **mốc gốc của yêu cầu** (`Milestone.id`). API gom các lớp sử dụng mốc này, lấy phiên bản mới nhất của mỗi nhóm tại từng mốc lớp. Mỗi phần tử gồm `groupName`, `submission` và `acceptance`. Dùng `submission.id` để nghiệm thu và `submission.fileId` để xác định tệp.
* `POST /enterprise/submissions/{submissionId}/acceptance` tạo hoặc cập nhật kết quả cho phiên bản đã chọn. Mỗi lần lưu, các thành viên nhận thông báo trong ứng dụng.

```json
{"status":"NEEDS_REVISION","feedback":"Bổ sung hướng dẫn chạy thử."}
```

Trường `status` bắt buộc và nhận một trong ba giá trị `APPROVED`, `NEEDS_REVISION`, `REJECTED`. Kết quả gồm `id`, `submissionId`, `versionNumber`, `status`, `feedback`, `evaluatedAt`.

## Giảng viên · UC14

* `GET /lecturer/milestones/{milestoneId}/submissions` nhận ID **mốc lớp học phần** (`AssignmentMilestone.id`). Mỗi nhóm đang hoạt động có `groupId`, `groupName`, `progress` và `submissions`. Mỗi phiên bản gồm `submission` và `grade`, sắp theo phiên bản mới nhất trước. Nhóm chưa nộp có `submissions` rỗng.
* `POST /lecturer/submissions/{submissionId}/grade` tạo hoặc cập nhật điểm nháp. Điểm bắt buộc, từ 0 đến 10, tối đa hai chữ số thập phân. Sửa điểm đã công bố trả về HTTP 409.

```json
{"score":8.75,"comment":"Cần bổ sung kiểm thử tích hợp."}
```

* `PATCH /lecturer/evaluations/{evaluationId}/publish` dùng `id` của điểm nháp, không cần thân yêu cầu. Lần công bố đầu tiên ghi thời gian và thông báo cho nhóm. Gọi lại giữ nguyên thời gian công bố.

Kết quả chấm điểm gồm `id`, `submissionId`, `versionNumber`, `score`, `comment`, `published`, `publishedAt`.

## Sinh viên · UC18

`GET /student/groups/{groupId}/evaluations` chỉ dành cho thành viên nhóm. API trả về tất cả mốc theo `orderIndex`. Mỗi phần tử có ba trường.

| Trường | Nội dung |
| --- | --- |
| `milestone` | Mốc lớp học phần, gồm cả `sourceMilestoneId` nếu có mốc gốc |
| `academicResults` | Danh sách điểm đã công bố. Hiển thị “Chưa công bố” khi mảng rỗng |
| `acceptanceResults` | Danh sách kết quả nghiệm thu, độc lập với việc công bố điểm |

Hai danh sách xếp theo phiên bản giảm dần. Ghép kết quả theo `submissionId` vì giảng viên và doanh nghiệp có thể đánh giá các phiên bản khác nhau.
