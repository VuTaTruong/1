# VutaRide 5.4.0 – Background Safety

## Mục tiêu
Chuyển giám sát an toàn dừng lâu từ UI của tab An toàn vào `RideTrackingService`, dịch vụ foreground đang nhận GPS trong lúc ghi hành trình. Việc chuyển tab hoặc thu nhỏ giao diện không làm dừng bộ giám sát.

## Thay đổi
- Dùng `SafetyEventPolicy` ngay trong callback GPS của dịch vụ ghi hành trình.
- Theo dõi dừng lâu từ mẫu GPS có độ chính xác 0.1–35 m; reset khi dữ liệu gián đoạn, xe di chuyển, tạm dừng hoặc kết thúc chuyến đi.
- Lưu sự kiện gần nhất và trạng thái giám sát vào `vutaride_safety` SharedPreferences.
- Thêm kênh thông báo mức độ cao riêng cho cảnh báo dừng lâu và GPS mất tín hiệu/tắt GPS.
- Thêm công tắc bật/tắt giám sát nền trong Trung tâm An toàn; mặc định bật.
- Không tự gọi điện, gửi SMS, kích hoạt SOS hoặc chia sẻ vị trí.

## Điều kiện và giới hạn
- Chỉ giám sát khi người dùng đã bắt đầu ghi hành trình và dịch vụ GPS foreground còn hoạt động.
- Cần quyền vị trí phù hợp và quyền thông báo để nhận cảnh báo hệ thống. Nếu người dùng từ chối thông báo, hệ điều hành có thể không hiển thị cảnh báo.
- Android có thể giới hạn hoạt động nếu người dùng buộc dừng ứng dụng, tắt quyền vị trí hoặc hệ thống kết thúc dịch vụ.
- Chưa có giám sát sau khi kết thúc chuyến đi hoặc khi chưa bắt đầu ghi.

## Phiên bản
- versionName: 5.4.0
- versionCode: 76
