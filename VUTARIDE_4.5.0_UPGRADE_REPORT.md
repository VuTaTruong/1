# VutaRide 4.5.0 – Smart Navigation & Multi-Vehicle Dashboard

## Nền tảng
- Nâng cấp trực tiếp từ mã nguồn 4.3.5; giữ các module nhạc/YouTube, GPS tracking, lịch sử, Auto Pause, nhiên liệu, trạm nhiên liệu, bản đồ offline và đồng bộ hiện có.
- Android `versionCode=57`, `versionName=4.5.0`.

## Nội dung tích hợp

### 1. Dẫn đường giọng nói và tự tìm lại tuyến
- Giữ TTS tiếng Việt và nhắc rẽ dựa trên hình học tuyến hiện có.
- Lưu tọa độ điểm đến sau khi geocode để có thể tính lại tuyến từ vị trí GPS hiện tại.
- Chỉ kích hoạt tự tìm lại tuyến sau ít nhất 3 mẫu GPS liên tiếp vượt ngưỡng lệch tuyến; giới hạn tối thiểu 45 giây giữa hai lần thử để tránh gọi máy chủ liên tục.
- Tuyến thay thế dùng BRouter cho xe đạp; OSRM driving làm phương án dự phòng cho xe cơ giới.
- Không tự tính lại tuyến GPX được nhập vì không có điểm đích đã xác nhận.

### 2. Cảnh báo giao thông và tốc độ
- Tích hợp truy vấn OpenStreetMap/Overpass theo vùng lân cận khoảng 300 m, giới hạn tần suất khoảng một lần mỗi phút.
- Cảnh báo bằng TTS cho camera/điểm nguy hiểm được gắn thẻ và ở gần; không đọc mọi đối tượng biển báo chung chung.
- Tốc độ cảnh báo lấy từ cấu hình riêng `bicycle`, `motorcycle`, `car`, `large` đã lưu trong `traffic_alert_settings`.
- Dữ liệu OSM có thể thiếu, cũ hoặc không được kiểm chứng tại hiện trường; không thay thế biển báo giao thông.

### 3. Dashboard phương tiện
- Thêm tab Dashboard độc lập với lựa chọn xe đạp, xe máy, ô tô con, xe lớn.
- Hiển thị tốc độ GPS, quãng đường, thời gian, tốc độ trung bình/tối đa và trạng thái Auto Pause của phiên đang ghi.
- Hiển thị tổng số lần nhập nhiên liệu, lít và chi phí từ hồ sơ nhiên liệu thủ công; không giả lập cảm biến bình xăng.
- Giữ tab Phân tích dành cho tập luyện xe đạp.

## Giới hạn đã biết
- OSRM công khai là đồ thị đường cơ giới dùng chung, không xác minh đầy đủ đường cấm xe máy ở Việt Nam và không áp dụng chiều cao/tải trọng/chiều rộng xe tải. Không được xem đây là định tuyến xe tải đã kiểm chứng.
- Overpass/OpenStreetMap không đảm bảo độ phủ camera, biển báo, giới hạn tốc độ hoặc vùng nguy hiểm. Khi không có dữ liệu, ứng dụng không khẳng định rằng đường không có cảnh báo.
- Tự tìm lại tuyến chỉ hoạt động khi có tuyến tính từ điểm đến đã geocode, GPS đang ghi và kết nối mạng. Không tự reroute tuyến GPX nhập.
- Dashboard dùng số liệu GPS của phiên ghi hiện tại. Dữ liệu nhiên liệu và tầm hoạt động là ước tính dựa trên nhật ký nhập tay.

## Kiểm tra
- Đã kiểm tra ZIP nền 4.3.5 có 128 mục và `ZipFile.testzip()` không phát hiện lỗi.
- Chưa chạy được Gradle build trong môi trường đóng gói vì dự án không có `gradlew` và môi trường không cài Gradle.
- Chưa kiểm thử trên thiết bị Android thật; cần mở dự án trong Android Studio, Sync Gradle, Assemble Debug và thử GPS/TTS/Overpass trên thiết bị.
