# VutaRide Sport Performance 2.0 – ghi chú nâng cấp

## Nguyên tắc
- Bổ sung các phần phân tích vào cuối nội dung tab Thể thao; không thay thế hoặc di chuyển dashboard GPS, nút bắt đầu/tạm dừng/kết thúc, thống kê nghỉ, cảm biến hay bản đồ hiện có.
- Giữ nguyên cơ sở dữ liệu chuyến đi và lịch sử cũ.

## Nội dung bổ sung
1. **Phân tích thời gian:** tổng thời gian theo giờ bắt đầu/kết thúc, thời gian vận động thực tế lấy từ bộ đếm `movingSeconds`, thời gian nghỉ và tỷ lệ nghỉ.
2. **Hiệu suất:** tốc độ trung bình khi di chuyển, tốc độ tối đa, tổng leo cao và biểu đồ cột từ tối đa 90 mẫu GPS gần nhất.
3. **Thành tích từng chặng:** tính các chặng 1 km và đoạn chưa đủ 1 km từ các điểm GPS có timestamp trong cơ sở dữ liệu; hiển thị thời gian và tốc độ trung bình mỗi chặng.
4. **Lịch sử/báo cáo:** hiển thị tối đa 3 chuyến gần nhất, có thể mở rộng tối đa 20 chuyến; gồm hoạt động, ngày giờ, quãng đường, thời gian vận động, tốc độ trung bình/tối đa và độ cao tăng.

## Thay đổi kỹ thuật
- `LiveRide` nhận thêm `rideId` và `movingSeconds`.
- `RideTrackingService` gửi hai trường này trong broadcast trạng thái và broadcast kết thúc để giao diện đọc dữ liệu cùng phiên.
- `MainActivity.kt` thêm khu vực phân tích và lịch sử; truy vấn track points/lịch sử trên `Dispatchers.IO`.
- Không thay đổi schema SQLite; sử dụng các bảng `rides` và `track_points` hiện có.

## Giới hạn dữ liệu
- Calories không hiển thị trong bản này vì dữ liệu lưu hiện tại không có đầu vào cân nặng/cảm biến đủ tin cậy; không tự tạo số liệu ước tính.
- Nhịp tim và cadence tiếp tục phụ thuộc cảm biến đã ghép nối và quyền truy cập hiện có.
- Thành tích chặng được tính từ GPS đã lưu; chất lượng phụ thuộc độ chính xác GPS và mật độ mẫu.

## Kiểm thử
- Đã kiểm tra cấu trúc ZIP và rà soát tĩnh các điểm nối dữ liệu mới.
- Chưa thể chạy Android Gradle Build trong môi trường này vì gói nguồn không kèm Gradle Wrapper và môi trường không có Gradle cài đặt. Cần mở project bằng Android Studio để chạy Gradle Sync, assembleDebug và kiểm thử trên thiết bị.
