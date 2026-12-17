# VutaRide 5.6.0 Alpha 04 — Emergency SOS

## Thay đổi
- Nâng `versionCode` lên 82 và `versionName` thành `5.6.0-alpha04`.
- Bổ sung vùng SOS nhanh trong Trung tâm khẩn cấp.
- SOS chỉ bật khi đã lưu số liên hệ và có tọa độ GPS trong phiên màn hình hiện tại.
- Bộ đếm 5 giây cho phép hủy trước khi mở ứng dụng SMS với nội dung SOS và liên kết Google Maps.
- Không tự gọi điện, không tự gửi SMS; người dùng vẫn xem và xác nhận trong ứng dụng Điện thoại/SMS.
- Giữ nguyên luồng gọi 112/113/114/115 qua ACTION_DIAL, quản lý liên hệ, lấy GPS mới, bản đồ và chia sẻ vị trí.

## Giới hạn / an toàn
- Đây là SOS hỗ trợ soạn tin, không phải dịch vụ giám sát 24/7 và không đảm bảo tin nhắn được gửi/nhận.
- Chưa có gửi SMS nền, chia sẻ vị trí trực tiếp liên tục, phát hiện va chạm tự động hoặc phát tín hiệu SOS tới máy chủ.
- Bộ đếm bắt đầu khi người dùng chạm nút; không có cảm biến crash chạy nền.
- GPS có thể sai số hoặc không khả dụng; người dùng cần kiểm tra vị trí hiển thị trước khi gửi.

## Xác minh
- Kiểm tra cấu trúc ZIP, diff và cú pháp XML/manifest.
- Chưa xác nhận Gradle build, Kotlin compile, unit test, lint, emulator hoặc thiết bị thật trong môi trường này.
