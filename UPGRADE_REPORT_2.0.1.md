# VutaRide Android 2.0.1 — YouTube Browser Mode

## Thay đổi
- Thay trình phát iframe được tạo bằng HTML bằng WebView tải trực tiếp trang YouTube mobile (`https://m.youtube.com/`).
- Video/playlist được chọn mở trang xem YouTube chính thức, cho phép tiếp tục duyệt nội dung trong cùng màn hình ứng dụng.
- Thêm thanh địa chỉ/tìm kiếm, Back, Forward, Reload và nút điều hướng. Từ khóa nhập vào thanh địa chỉ được chuyển thành tìm kiếm YouTube.
- Bật JavaScript, DOM storage, cookies bên thứ ba và cấu hình phát media; thêm tiến trình tải và thông báo lỗi.
- Tăng versionCode lên 25 và versionName lên 2.0.1.

## Lưu ý
- Đây là WebView của Android, không phải trình duyệt Chrome đầy đủ. Một số luồng đăng nhập Google có thể bị Google chặn trong WebView nhúng; khi đó dùng app YouTube/Chrome để đăng nhập.
- Không thể bảo đảm mọi video đều phát: nội dung bị giới hạn vùng, giới hạn độ tuổi, bản quyền hoặc chính sách tài khoản vẫn tuân theo quy định của YouTube.
- Chưa build APK hoặc chạy kiểm thử thiết bị thật trong môi trường hiện tại (không có Gradle wrapper/Android SDK được xác nhận). Cần kiểm tra trên điện thoại trước khi phát hành.
