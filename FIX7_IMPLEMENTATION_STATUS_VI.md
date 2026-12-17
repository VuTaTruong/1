# VutaRide 5.6.0 Alpha10 Fix7 – Implementation status

## Đã đưa vào mã nguồn trong gói này
- Tăng versionCode lên 92, versionName `5.6.0-alpha10-fix7`.
- Khai báo quyền SMS và các thành phần Android cần cho vai trò SMS mặc định: `SMS_DELIVER`, `WAP_PUSH_DELIVER`, `SENDTO`, `RESPOND_VIA_MESSAGE`.
- Thêm yêu cầu đặt VutaRide làm ứng dụng SMS mặc định trong Smart Safety Panel.
- Thêm `IncomingSmsReceiver`: ghép các phần SMS, đánh giá chính sách, ghi hộp thư nội bộ `IN` hoặc `SPAM`, ghi điểm rủi ro và lịch sử lọc.
- SMS bình thường được ghi vào Android SMS Provider; SMS bị lọc được giữ trong kho VutaRide.
- Bổ sung từ khóa chặn và tự động lọc khi điểm heuristic đạt ngưỡng cấu hình (mặc định 80/100). Danh sách trắng được kiểm tra trước danh sách đen/từ khóa.
- Thêm màn hình soạn SMS tối thiểu và dịch vụ trả lời nhanh.
- Ưu tiên danh sách trắng trước danh sách đen, từ khóa và phân tích rủi ro.

## Chưa được coi là hoàn tất / cần kiểm thử tiếp
- MMS receiver mới chỉ ghi nhận sự kiện; chưa giải mã PDU, tải media hoặc hiển thị hội thoại MMS.
- Chưa xây dựng giao diện hộp thư hội thoại hoàn chỉnh, tìm kiếm, trả lời, xóa và đồng bộ trạng thái đọc giữa kho nội bộ và Android SMS Provider.
- Chưa nhập lịch sử SMS hiện có từ Android provider; chưa xử lý đầy đủ multipart edge cases, SIM kép, RCS, delivery reports và trạng thái gửi.
- `SMS_DELIVER` receiver và vai trò mặc định cần kiểm thử trên thiết bị/API thực tế; chính sách Play Store/Google Play có thể giới hạn quyền SMS nếu phân phối qua Play.
- Bộ phân tích lừa đảo là heuristic offline, có thể báo nhầm hoặc bỏ sót; ngưỡng có thể chỉnh.
- Chưa build APK trong môi trường này: không tìm thấy Gradle/Android SDK được cấu hình. Chưa có kết quả kiểm thử thiết bị.

## Kiểm thử bắt buộc trước phát hành
1. Cài APK debug/release, cấp vai trò SMS mặc định, gửi SMS đến từ SIM khác.
2. Xác minh SMS cho phép xuất hiện trong Android SMS Provider và kho `IN`.
3. Xác minh SMS danh sách đen/từ khóa/rủi ro cao được đưa vào `SPAM`, không phát lộ trong inbox hệ thống; xác minh lịch sử và thông báo.
4. Xác minh danh sách trắng luôn cho phép dù trùng từ khóa hoặc điểm heuristic cao.
5. Thử SMS multipart, sender alphanumeric, số ẩn, dual-SIM, reboot, quyền bị thu hồi và thay đổi app SMS mặc định.
6. Regression test toàn bộ cuộc gọi, GPS, bản đồ, EQ 10B/20B/31B, âm thanh và lái xe.


## Đợt tiếp theo – Quiet Schedule Engine
- Đã thêm `QuietScheduleStore.kt` hỗ trợ nhiều lịch tuần/ngày cụ thể và lịch qua đêm.
- Đã tách lịch khỏi công tắc bảo vệ tổng trong `SpamPolicy`.
- Danh sách đen tường minh tiếp tục có hiệu lực ngoài khung giờ tránh làm phiền.
- Đã thêm `QuietScheduleStoreTest.kt`; chưa chạy được do môi trường chưa có Gradle/Android SDK.
- Giao diện quản lý nhiều lịch chưa được nối, chưa tuyên bố hoàn tất tính năng.
