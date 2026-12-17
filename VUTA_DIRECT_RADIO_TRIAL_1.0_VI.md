# VUTA Direct Radio – Trial 1.0

## Mục tiêu bản thử nghiệm
Tích hợp tab **Bộ đàm** vào VutaRide, dùng Android Wi-Fi Direct (Wi-Fi P2P) để hai điện thoại Android phát hiện và ghép nối trực tiếp, không cần SIM hoặc Internet. Wi-Fi trên hai máy vẫn phải bật.

## Đã triển khai trong mã nguồn
- Thêm tab Bộ đàm, không xóa hoặc đổi thứ tự các tab cũ.
- Giao diện VUTA Direct Radio theo giao diện tối hiện có.
- Xin quyền Nearby Wi-Fi Devices trên Android 13+; xin quyền vị trí chính xác khi chạy Android 12L trở xuống theo yêu cầu nền tảng.
- Quét thiết bị Wi-Fi Direct lân cận.
- Hiển thị danh sách thiết bị, trạng thái và gửi yêu cầu kết nối P2P.
- Theo dõi broadcast trạng thái Wi-Fi Direct và trạng thái nhóm kết nối.
- Có thông báo rõ đây chưa phải truyền thoại.

## Chưa triển khai / không được hiểu nhầm
- Chưa có truyền âm thanh PTT qua socket.
- Chưa có cuộc gọi đến, chuông/rung, chấp nhận hoặc từ chối cuộc gọi.
- Chưa có gọi nhóm, định tuyến âm thanh hoặc chạy nền liên tục.
- Chưa đo khoảng cách thực tế; tầm hoạt động phụ thuộc chipset, anten, môi trường và thiết bị.
- Wi-Fi Direct không biến điện thoại thành bộ đàm RF chuyên dụng và không hoạt động khi Wi-Fi bị tắt.

## Cách thử trên hai điện thoại
1. Cài cùng bản APK thử nghiệm lên hai điện thoại Android có hỗ trợ Wi-Fi Direct.
2. Bật Wi-Fi trên cả hai máy; không cần kết nối vào router hay bật dữ liệu di động.
3. Mở VutaRide > tab **Bộ đàm** trên cả hai máy.
4. Cấp quyền thiết bị lân cận (Android 13+) hoặc vị trí (Android 12L trở xuống) khi được hỏi.
5. Nhấn **Tìm điện thoại ở gần**. Chọn thiết bị còn lại để gửi yêu cầu kết nối.
6. Chờ hệ điều hành hoàn tất ghép nối; kiểm tra trạng thái trên cả hai máy.

Nếu không tìm thấy thiết bị, bật dịch vụ vị trí trên Android 12L trở xuống, tắt/bật Wi-Fi, giữ hai máy gần nhau và quét lại. Một số nhà sản xuất giới hạn Wi-Fi Direct hoặc yêu cầu xác nhận kết nối ở phần hệ thống.

## Kiểm thử phát hành
Nguồn đã được kiểm tra cấu trúc XML và rà soát các điểm tích hợp. Môi trường hiện tại không có Android SDK/Gradle wrapper nên chưa xác nhận biên dịch APK, cài đặt hoặc kết nối thực tế trên hai thiết bị. Cần chạy Gradle build và thử trên hai máy thật trước khi phát hành.
