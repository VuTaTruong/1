# VutaRide 5.6.0 ALPHA10 – Bổ sung thống kê thời gian nghỉ tab Thể thao

## Phạm vi
- Chỉ bổ sung khu vực thống kê thời gian hành trình và nghỉ trong tab Thể thao.
- Giữ nguyên các khu vực UI/chức năng hiện hữu.

## Nội dung
- Ghi nhận thời điểm bắt đầu và kết thúc chuyến đi.
- Cộng dồn tổng thời gian tạm nghỉ.
- Đếm số lần nghỉ, bao gồm tạm dừng thủ công và tự tạm dừng do tính năng auto-pause.
- Lưu thời điểm bắt đầu/kết thúc và thời lượng từng lần nghỉ.
- Với mỗi lần nghỉ, cập nhật số km đã đi từ lúc tiếp tục sau lần nghỉ đó đến lần nghỉ tiếp theo hoặc đến khi kết thúc chuyến đi.
- Lưu dữ liệu thống kê vào trạng thái khôi phục chuyến đi để không mất khi tiến trình dịch vụ được khôi phục.

## Tệp đã chỉnh sửa
- `app/src/main/java/com/vutaride/app/MainActivity.kt`
- `app/src/main/java/com/vutaride/app/RideTrackingService.kt`

## Kiểm tra
- Đã kiểm tra các điểm tích hợp broadcast, khôi phục trạng thái và luồng pause/resume/stop bằng rà soát mã nguồn.
- Chưa chạy được Android Gradle build trong môi trường đóng gói này vì gói nguồn không kèm `gradlew`/Gradle Wrapper và môi trường không có lệnh `gradle`.
- Cần mở dự án bằng Android Studio hoặc môi trường Android SDK/Gradle để chạy build và kiểm thử thiết bị thực tế.
