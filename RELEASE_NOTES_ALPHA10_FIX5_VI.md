# VutaRide 5.6.0 ALPHA10 FIX5

## Sửa lỗi an toàn và định vị
- Nút GỬI VỊ TRÍ lấy tọa độ mới bằng LocationManager, không phụ thuộc dữ liệu hành trình `live.points`.
- Khi chưa cấp quyền, ứng dụng yêu cầu quyền vị trí Android; khi có tọa độ sẽ mở ứng dụng SMS với nội dung SOS, liên kết Google Maps và số liên hệ khẩn cấp đã lưu (nếu có).
- Nếu dịch vụ vị trí tắt hoặc không lấy được GPS, ứng dụng thông báo rõ và không gửi tọa độ hành trình cũ.
- Waze WebView xử lý yêu cầu Geolocation và xin quyền vị trí Android; chỉ cấp cho HTTPS thuộc miền Waze. Camera/microphone của WebView tiếp tục bị từ chối.
- Bổ sung kiểm thử allow-list origin Waze.

## Giới hạn xác minh
Bản ZIP nguồn được cập nhật. Môi trường đóng gói hiện tại không có Gradle Wrapper, Gradle cài đặt hoặc Android SDK nên chưa thể chạy Android build/test và chưa thể tạo APK đã biên dịch. Cần mở dự án trong Android Studio có SDK/Gradle phù hợp để xác nhận build cuối.
