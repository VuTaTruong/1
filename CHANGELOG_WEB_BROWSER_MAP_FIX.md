# VutaRide – Web Browser / Google Maps update

## Changes
- Giữ Google Maps (`https://www.google.com/maps/`) làm trang chủ của trình duyệt trong ứng dụng.
- Đổi nhãn giao diện thành VUTARIDE WEB BROWSER để thể hiện đây là trình duyệt web, không phải bản đồ nhúng.
- Bổ sung cấu hình WebView cho cookie bên thứ ba, cơ sở dữ liệu web, JavaScript, DOM Storage, định vị địa lý, viewport và Safe Browsing.
- Khi một trang web yêu cầu vị trí, ứng dụng xin quyền vị trí Android; chỉ cấp vị trí cho WebView sau khi người dùng chấp thuận quyền hệ thống.
- Cho phép các liên kết HTTP/HTTPS tiếp tục mở trong WebView; liên kết scheme ứng dụng như tel/mailto được chuyển sang ứng dụng phù hợp của Android.
- Bổ sung nhận diện lỗi tải trang chính và lỗi HTTP để hỗ trợ chẩn đoán thay vì chỉ hiện thông báo lỗi chung.
- Giữ giới hạn an toàn: không cấp quyền camera/microphone cho trang web và không bật truy cập file cục bộ.

## Verification
- Đã rà soát nội dung mã nguồn và kiểm tra cấu trúc ZIP.
- Chưa chạy được Gradle build trong môi trường đóng gói này vì dự án không kèm `gradlew` và môi trường không có lệnh `gradle`.
- Cần mở dự án bằng Android Studio, Sync Gradle, build và kiểm tra thực tế trên thiết bị. Khả năng tải Google Maps còn phụ thuộc WebView/Android System WebView, mạng và chính sách Google.
