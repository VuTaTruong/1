# VutaRide 3.4.0 — Premium UI refresh

## Giao diện điều hướng
- Thay thanh điều hướng dày đặc bằng dock ngang có thể vuốt trái/phải để đến đủ 11 khu vực.
- Biểu tượng được đặt trong vùng chạm bo góc; tab đang chọn có nền xanh olive, nhãn đậm và gạch nhấn.
- Thêm chuyển động spring cho tỷ lệ và màu biểu tượng khi đổi tab.
- Giữ nguyên thứ tự và hành vi các đích đến hiện có.

## Trình phát nhạc
- Thiết kế lại thẻ Now Playing với nền chuyển sắc, artwork biểu tượng, trạng thái phát và thông tin nghệ sĩ.
- Nút phát/tạm dừng lớn hơn, thao tác bài trước/bài tiếp/dừng được tách rõ.
- Đưa Thư viện và Thêm nhạc thành hai hành động chính dễ chạm.
- Giữ nguyên MusicPlaybackService, MediaStore, chọn tệp, DSP/EQ và các hiệu ứng âm thanh.

## Xác minh
- Đã cập nhật versionName 3.4.0 / versionCode 44.
- Chưa thể chạy Gradle build trong môi trường chỉnh sửa vì không có Gradle executable/wrapper. Cần mở dự án bằng Android Studio và chạy `assembleDebug`.
