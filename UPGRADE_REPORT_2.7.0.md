# VutaRide 2.7.0 – Family Live Tracking

## Android
- Nâng versionCode lên 35 và versionName lên 2.7.0.
- Màn hình Đồng bộ hiển thị mã phiên hiện tại.
- Thêm thao tác tạo liên kết theo dõi 12 giờ qua API HTTPS; URL được chuyển sang Android Share Sheet.
- Giữ cơ chế bật chia sẻ chủ động, gửi điểm GPS khi ứng dụng đang hoạt động.

## Máy chủ tự triển khai
- Thêm `server/`: Node.js + Express + SQLite, Dockerfile và docker-compose.
- Nhận payload tương thích API POST `/api/v1/locations` của 2.6.
- Tạo liên kết xem vị trí ngẫu nhiên 256-bit, hết hạn 1–72 giờ (mặc định 12 giờ); chỉ lưu SHA-256 token.
- Trang xem vị trí cập nhật 15 giây/lần; có thể thu hồi liên kết bằng API.
- Bảo vệ bằng bearer secret, HTTPS deployment requirement, rate limiting, Helmet, giới hạn payload và retention cơ bản.

## Giới hạn / kiểm thử
- Chưa có hosting VutaRide do người dùng sở hữu; cần triển khai server và reverse proxy HTTPS, cấu hình `.env`, sau đó nhập URL và token vào ứng dụng.
- Người có liên kết có thể xem vị trí đến khi hết hạn/thu hồi; không gửi liên kết công khai.
- Chưa bảo đảm tracking nền; ứng dụng cần đang hoạt động để gửi điểm.
- Bản đồ trang web cần internet.
- Cần chạy `npm install` và `npm run check` trong thư mục server; Android APK chưa build do môi trường không có Android SDK/Gradle.
