# VutaRide 5.6.0 Alpha10 Fix6 – Call Guard & Audio EQ

## Đã cập nhật
- Bổ sung giao diện quản lý Danh sách trắng (ALLOW) và Danh sách đen (BLOCK), thêm/xóa số và ghi chú.
- Danh sách trắng được ưu tiên cho phép; số khẩn cấp luôn được miễn chặn.
- Bổ sung công tắc bật/tắt bảo vệ, chặn số trong danh bạ, chặn số ngoài danh bạ, chặn số ẩn danh và bật/tắt danh sách đen cho cuộc gọi.
- Yêu cầu quyền READ_CONTACTS riêng; khi chưa có quyền, chính sách danh bạ fail-open để tránh chặn nhầm hàng loạt.
- Bổ sung lịch chặn theo giờ bắt đầu/kết thúc và các ngày trong tuần; hỗ trợ lịch qua đêm theo ngày bắt đầu.
- Bổ sung bật/tắt áp dụng danh sách đen cho SMS; danh sách trắng ưu tiên trước bộ phân loại SMS trong hàm chính sách.
- Thu gọn chiều cao mỗi hàng EQ theo số băng tần: 10B/20B/31B để giảm tràn giao diện.

## Giới hạn cần hoàn thiện ở bước tiếp theo
- Chặn cuộc gọi thực tế cần người dùng cấp vai trò Android Call Screening (Android 10+). Thiết bị cũ hơn không có cùng API sàng lọc.
- Bộ lọc SMS hiện mới có chính sách phân loại và giao diện phân tích thủ công; chưa đăng ký SMS_RECEIVED/default SMS role để tự động chuyển SMS vào vùng chặn. Không quảng bá là đã chặn SMS hệ thống.
- Chưa sao chép mã nguồn, giao diện độc quyền hoặc tài nguyên của BKAV; chỉ triển khai các nhóm chức năng tương đương theo yêu cầu.
- Chưa chạy được Gradle build trong môi trường hiện tại vì không có Gradle/Gradle Wrapper; cần build và kiểm thử trên Android Studio trước khi phát hành APK.
