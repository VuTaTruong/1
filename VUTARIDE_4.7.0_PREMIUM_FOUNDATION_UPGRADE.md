# VutaRide 4.7.0 — Premium Foundation Upgrade

## Mục tiêu
Thiết lập mốc phát hành 4.7.0 trên nền mã nguồn 4.6.5, giữ nguyên applicationId `com.vutaride.app`, dữ liệu cục bộ và các hệ thống GPS, bản đồ, nhạc, DSP, Bluetooth, SQLite và sao lưu hiện có.

## Thay đổi trong gói này
- Nâng `versionName` lên `4.7.0` và `versionCode` lên `63` để tạo bản cập nhật kế tiếp.
- Giữ nguyên `applicationId`, `minSdk`, `targetSdk`, `compileSdk`, dependency versions và Java/Kotlin JVM target nhằm tránh thay đổi nền tảng ngoài phạm vi đã kiểm chứng.
- Cập nhật GitHub Actions để nhận diện đúng phiên bản 4.7.0, chạy unit-test task trước khi đóng gói Debug APK và đặt tên artifact theo phiên bản mới.
- Giữ nguyên các xử lý WebView bản đồ, phục hồi renderer và cuộn tab Nhạc từ 4.6.5.

## Kết quả rà soát bảo mật tĩnh
- WebView đã tắt `allowFileAccess` và `allowContentAccess`, bật Safe Browsing, hủy kết nối khi lỗi chứng chỉ TLS và từ chối quyền camera/microphone trong luồng hiện tại.
- Ứng dụng vẫn bật cleartext traffic ở Manifest; WebView trình duyệt cũng chấp nhận URL HTTP và mixed-content ở chế độ compatibility. Không tự ý tắt các thiết lập này trong bản nền tảng vì có thể làm hỏng các trang HTTP người dùng chủ động mở hoặc nội dung web bản đồ cũ. Đây là hạng mục cần tách chính sách mạng theo miền và kiểm thử trước khi siết chặt.
- JavaScript, DOM Storage và cookie bên thứ ba vẫn được bật cho tương thích trang bản đồ/trình duyệt. Cần tiếp tục giới hạn quyền theo origin trước khi triển khai các luồng web nhạy cảm.

## Kiểm thử và giới hạn xác nhận
- Đã kiểm tra cấu trúc Gradle, Manifest, cấu hình SDK/JVM và các điểm WebView chính bằng rà soát tĩnh.
- Chưa xác nhận biên dịch APK trong môi trường hiện tại: gói nguồn không kèm Gradle Wrapper và môi trường thực thi không có Gradle/Android SDK.
- Workflow GitHub Actions đã được cập nhật để chạy `:app:testDebugUnitTest` và `:app:assembleDebug` trên runner Android có SDK. Kết quả thực tế chỉ có sau khi workflow được chạy trên GitHub hoặc build trong Android Studio.
- Chưa tuyên bố có kiểm thử thiết bị thật cho GPS nền, Bluetooth, WebView, phát nhạc hoặc phục hồi dữ liệu.

## Các bước bắt buộc trước phát hành
1. Mở dự án bằng Android Studio và đồng bộ Gradle.
2. Chạy `gradle :app:testDebugUnitTest` và `gradle :app:assembleDebug` (hoặc chạy workflow GitHub Actions).
3. Cài APK lên thiết bị thật; kiểm tra đăng nhập/đăng xuất, 14 tab, WebView bản đồ, cuộn tab Nhạc, GPS khi khóa màn hình, Bluetooth và sao lưu/khôi phục.
4. Chỉ phát hành sau khi xác nhận build thành công và dữ liệu cũ được giữ nguyên.
