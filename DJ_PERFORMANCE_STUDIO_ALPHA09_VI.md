# VutaRide 5.6.0 Alpha 09 – DJ Performance Studio

## Bổ sung
- Dynamic Bass: tăng cường dải trầm có kiểm soát theo envelope năng lượng bass; có headroom tự động và limiter đỉnh -1 dBFS hiện hữu.
- Stereo Width: điều khiển mid/side từ mono (0%) đến 150%; 100% giữ độ rộng stereo gốc.
- Beat Pulse: chỉ báo transient/pulse ước lượng từ thay đổi RMS theo khung FFT; không phải beat-grid/BPM detector chính xác.
- Next Track Fade: thao tác Next thực hiện fade-out, chuyển bài, fade-in theo thời gian 0–8 giây. Đây là chuyển tiếp fade tuần tự, KHÔNG phải crossfade hai bài chồng lấp/dual-deck.
- Cài đặt DJ được lưu trong SharedPreferences.
- Giữ lại Audio Lab, EQ 31-band, Parametric EQ, Spectrum Analyzer, VU/Peak, preset và các chức năng ứng dụng khác.

## An toàn và giới hạn
- Stereo Width trên 100% có thể gây vấn đề tương thích mono/pha.
- Dynamic Bass và EQ có thể giảm headroom; xử lý có limiter, nhưng cần kiểm tra nghe thực tế trên từng thiết bị.
- Beat Pulse là chỉ báo transient, không đưa ra BPM hoặc beat-grid.
- Fade chuyển bài áp dụng khi người dùng bấm Next / lệnh Skip to Next; không phải tự động crossfade ở mọi lần chuyển bài.
- Chưa xác nhận Gradle build, APK hoặc kiểm thử thiết bị trong môi trường đóng gói này.
