# VutaRide Android 2.5.0 — Sport Pro Safety

## Nâng cấp trong 2.5.0

- Nâng `versionCode` lên 33 và `versionName` lên `2.5.0`.
- Trung tâm an toàn có đếm ngược SOS 10 giây và nút hủy.
- Khi hết đếm ngược, ứng dụng mở trình soạn SMS Android với số liên hệ đã lưu và nội dung SOS kèm liên kết Google Maps nếu lấy được tọa độ.
- Không gửi SMS nền, không tự gọi điện và không yêu cầu quyền gửi SMS. Người dùng vẫn phải tự kiểm tra và nhấn Gửi.
- Giữ nguyên thống kê luyện tập, lịch sử, bản đồ, nhập MBTiles, chế độ chỉ dùng bản đồ đã lưu, GPX, YouTube Browser và sao lưu Google Drive từ 2.4.0.

## Giới hạn cần biết

- Chia sẻ vị trí vẫn là ảnh chụp tọa độ tại thời điểm cập nhật, chưa phải live tracking. Chia sẻ trực tiếp liên tục cần một dịch vụ máy chủ hoặc nền tảng đồng bộ có xác thực, thời hạn chia sẻ và cơ chế thu hồi; không thể triển khai an toàn chỉ bằng Android share intent.
- Bản đồ offline dùng dữ liệu MBTiles do người dùng tự nhập và bộ nhớ đệm bản đồ đã xem. Không tải hàng loạt tile từ máy chủ tile công cộng.
- SOS là luồng hỗ trợ mở ứng dụng SMS sau đếm ngược, không phải hệ thống cứu hộ tự động. Không thay thế số khẩn cấp địa phương.
- Liên hệ khẩn cấp được lưu cục bộ trong SharedPreferences và không mặc định được đưa vào bản sao lưu Drive.

## Kiểm tra

- Cần chạy Gradle build bằng Android SDK/JDK phù hợp và kiểm thử trên thiết bị thật trước khi phát hành.
- Gói mã nguồn không đồng nghĩa APK đã được build hoặc tính năng đã được xác nhận trên điện thoại.
