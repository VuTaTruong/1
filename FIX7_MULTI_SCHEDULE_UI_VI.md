# Fix7 – Giao diện quản lý nhiều lịch chặn

## Đã bổ sung
- Thay màn hình lịch tuần đơn bằng danh sách nhiều lịch độc lập.
- Tạo, sửa, xóa và bật/tắt từng lịch.
- Lịch tuần chọn thứ theo chuẩn ISO (T2 đến CN).
- Lịch ngày cụ thể nhập theo `YYYY-MM-DD`; lịch qua đêm tiếp tục sang ngày hôm sau theo bộ máy lịch đã thêm ở đợt trước.
- Giữ tương thích dữ liệu lịch cũ: lịch cũ được hiển thị từ `QuietScheduleStore.list()` và được chuyển sang định dạng JSON khi lưu thay đổi.
- Giữ nguyên danh sách trắng/đen, cấu hình cuộc gọi và các phần SMS hiện có.

## Cách dùng
1. Vào Smart Safety → Nhiều lịch chặn theo giờ/ngày.
2. Nhập tên, giờ bắt đầu/kết thúc.
3. Để trống ngày cụ thể và chọn thứ để tạo lịch lặp hàng tuần; hoặc nhập ngày `YYYY-MM-DD` để tạo lịch một lần.
4. Nhấn Thêm lịch. Dùng Sửa/Xóa hoặc công tắc ở từng lịch để quản lý.

## Giới hạn xác minh
Đã kiểm tra cấu trúc mã và đóng gói ZIP. Chưa có Gradle wrapper/Android SDK được cấu hình trong môi trường hiện tại nên chưa xác nhận biên dịch APK, chạy unit test hoặc kiểm thử giao diện trên thiết bị.
