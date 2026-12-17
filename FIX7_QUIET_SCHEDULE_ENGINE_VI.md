# VutaRide 5.6.0 Alpha10 Fix7 – Quiet Schedule Engine

## Đã bổ sung trong đợt tiếp theo
- `QuietScheduleStore`: lưu nhiều lịch độc lập trong SharedPreferences dưới dạng JSON.
- Hỗ trợ lịch theo nhiều thứ trong tuần và lịch cho một ngày cụ thể.
- Hỗ trợ lịch qua đêm; khoảng qua đêm được neo vào ngày bắt đầu.
- Hỗ trợ lịch cả ngày khi giờ bắt đầu bằng giờ kết thúc.
- Tương thích đọc lịch tuần cũ khi chưa có dữ liệu `rules_json`.
- Tách công tắc bảo vệ tổng khỏi lịch tránh làm phiền.
- Danh sách trắng và danh sách đen tường minh được đánh giá trước lịch; số trong danh sách đen tiếp tục bị chặn ngoài giờ lịch.
- Lịch chỉ giới hạn các quy tắc tránh làm phiền như chặn theo danh bạ/ngoài danh bạ/số ẩn và chế độ hạn chế.

## Kiểm thử đơn vị đã thêm
`QuietScheduleStoreTest` bao gồm lịch tuần, lịch qua đêm, ngày cụ thể và lịch cả ngày.

## Giới hạn hiện tại
- Engine và test đã được thêm nhưng giao diện CRUD nhiều lịch chưa được nối vào `SmartSafetyPanel`.
- Chưa chạy Gradle/JUnit hoặc Android instrumentation trong môi trường này.
- Lịch cũ chỉ được đọc tương thích; khi người dùng tạo/lưu lịch mới, dữ liệu mới dùng `rules_json`.
