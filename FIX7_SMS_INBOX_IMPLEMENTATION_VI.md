# Fix7 – Hộp thư SMS nội bộ

## Bổ sung trong đợt này
- Giao diện xem SMS đến (IN), tin đã lọc (SPAM) và SMS gửi đi (OUT).
- Tìm theo số người gửi hoặc nội dung.
- Lọc tin đã đánh dấu quan trọng.
- Mở rộng để xem toàn bộ nội dung và lý do lọc.
- Đánh dấu/bỏ đánh dấu quan trọng; xóa bản lưu trong kho VutaRide.
- Danh sách hiển thị tối đa 100 tin gần nhất mỗi lần mở mục.

## Giới hạn cần lưu ý
- Đây là giao diện cho dữ liệu đã lưu trong `SpamStore`, không phải tuyên bố đã đồng bộ hoàn chỉnh với mọi bản ghi trong Android SMS Provider.
- Xóa khỏi kho VutaRide không xóa bản ghi tương ứng trong ứng dụng SMS/Android Provider.
- MMS, RCS, khôi phục/đồng bộ trạng thái đọc và xóa hai chiều chưa được triển khai.
- Chưa chạy Gradle build, JUnit hoặc kiểm thử trên thiết bị trong môi trường hiện tại.
