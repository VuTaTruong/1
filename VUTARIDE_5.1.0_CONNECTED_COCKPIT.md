# VutaRide 5.1.0 – Connected Cockpit

## Mục tiêu
Nâng cấp Smart Cockpit 5.0.0 thành giao diện Connected Cockpit có chế độ tập trung, giảm thành phần điều hướng trên màn hình và cung cấp lối tắt đến Bản đồ/Nhạc.

## Thay đổi
- Thêm nút **Tập trung** trong Vehicle Dashboard.
- Khi bật chế độ tập trung, ẩn thanh điều hướng dưới và phần đầu trang để dành diện tích cho thông tin chuyến đi.
- Hiển thị tốc độ cỡ lớn, trạng thái/độ chính xác GPS, quãng đường, thời gian, tốc độ trung bình, tốc độ tối đa và độ cao tăng.
- Thêm lối tắt **Bản đồ** và **Nhạc**; chọn lối tắt sẽ chuyển tab và thoát chế độ tập trung.
- Có thể thoát bằng nút trên màn hình hoặc nút Back của Android.
- Chế độ phương tiện đang chọn tiếp tục được lưu bằng SharedPreferences như trước.
- Tăng versionCode lên 73 và versionName lên 5.1.0.

## Giới hạn và an toàn
- Đây là bảng thông tin từ dữ liệu chuyến đi hiện có; không giả lập chỉ dẫn rẽ hoặc dữ liệu giao thông.
- Chất lượng GPS được thể hiện dựa trên trường accuracy hiện có; khi chưa có số đo, ứng dụng báo đang chờ tín hiệu.
- Các lối tắt là thao tác giao diện; không tự động phát nhạc hoặc khởi chạy định tuyến.
- Người lái cần ưu tiên quan sát đường, không thao tác màn hình khi phương tiện đang di chuyển.

## Kiểm tra
Đã kiểm tra cấu trúc thay đổi, phiên bản, XML và đóng gói ZIP. Chưa chạy được Android Gradle build/Compose compiler trong môi trường tạo gói này; cần CI hoặc Android Studio có Android SDK để xác nhận compile, lint, unit test và APK.
