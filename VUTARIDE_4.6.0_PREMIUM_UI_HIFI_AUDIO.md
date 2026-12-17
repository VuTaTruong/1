# VutaRide 4.6.0 – Premium UI & Hi-Fi Audio

## Chốt lựa chọn
- Giao diện: Premium Dark, tông than xanh đậm và champagne gold.
- Chất âm mặc định: Balanced Hi-Fi.
- YouTubeScreen.kt được giữ nguyên, không chỉnh sửa.

## Nâng cấp
- Đồng bộ màu nhấn cao cấp trên toàn ứng dụng.
- Bổ sung các profile DSP: Cân bằng Hi-Fi, Bass sâu, Trong trẻo, Mạnh mẽ, Live Concert, Tai nghe, Âm thanh xe, Ấm áp; giữ các profile cũ để tương thích.
- EQ 10/20 dải, preamp, X-Bass, Crystalizer, AGC/limiter, virtualizer và reverb vẫn dùng pipeline Media3/DSP hiện có.
- Profile dùng chung một bảng đường cong giữa giao diện và playback service.
- Cài đặt mới và nút reset mặc định chuyển về Balanced Hi-Fi.
- Không xóa dữ liệu nhạc, lịch sử chuyến đi hoặc cấu hình xe.

## An toàn âm thanh
Các đường cong mới dùng mức tăng vừa phải. DSP hiện có tự dự trữ headroom theo EQ/X-Bass và giới hạn đỉnh ở khoảng -1 dBFS. Âm lượng/độ chi tiết thực tế còn phụ thuộc nguồn nhạc, codec, DAC, loa và tai nghe.

## Kiểm thử
ZIP integrity và source-level checks cần được chạy sau khi đóng gói. Chưa xác nhận Gradle build hoặc kiểm thử trên thiết bị nếu chưa có Android SDK/Gradle phù hợp.
