# VutaRide 5.6.0 Professional Smart Safety – Alpha 09

**DJ Performance Studio** tiếp tục trên nền Alpha 08 Audio Lab Studio.

### Tính năng
- Dynamic Bass có kiểm soát theo envelope năng lượng trầm.
- Stereo Width điều chỉnh mid/side 0–150%; 100% là độ rộng gốc.
- Beat Pulse hiển thị transient/pulse ước lượng từ tín hiệu RMS.
- Next Track Fade 0–8 giây: fade-out, chuyển track, fade-in khi dùng Next/Skip Next.
- Lưu thông số DJ trong SharedPreferences.
- Giữ lại 31-band Graphic EQ, 5-band Parametric EQ, DSP limiter, Audio Lab FFT, RMS/Peak meter và các phần khác từ Alpha 08.

### Giới hạn cần biết
- Beat Pulse chỉ là transient estimate, không phải BPM/beat-grid chính xác.
- Next Track Fade là fade tuần tự, không phải crossfade hai track chồng lấp.
- Stereo Width trên 100% có thể gây triệt tiêu pha khi phát mono.
- Limiter hiện tại vẫn là bảo vệ số học trên tín hiệu PCM, không thay thế đo kiểm thiết bị.
- Mã nguồn chưa được Gradle build hoặc chạy trên thiết bị thật trong môi trường này.
