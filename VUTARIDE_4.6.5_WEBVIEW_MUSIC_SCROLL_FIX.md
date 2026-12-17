# VutaRide 4.6.5 — WebView bản đồ và cuộn tab Nhạc

## Bản đồ / trình duyệt Web
- Giữ nguyên WebView làm vùng hiển thị bản đồ; không thay đổi màu nền khởi động Android để xử lý lỗi trang trắng.
- Chuẩn hóa User-Agent bằng cách chỉ bỏ dấu nhận diện `; wv`, giữ nguyên thông tin Chromium/Android còn lại.
- Bật rõ ràng tải ảnh, DOM storage, cookie bên thứ ba, tăng tốc phần cứng và chế độ mixed-content tương thích cho nội dung web bản đồ.
- Khi WebView renderer bị dừng, tạo lại WebView; nút Tải lại cũng khởi tạo lại nếu instance không còn.
- Không bỏ qua lỗi chứng chỉ TLS.

## Tab Nhạc
- Chuyển nội dung tab Nhạc về một vùng cuộn dọc liên tục.
- Bỏ vùng cuộn dọc lồng nhau trong Audio Lab và EQ; bỏ LazyColumn lồng trong vùng cuộn cha để tránh tranh chấp gesture và giới hạn chiều cao.
- Danh sách nhạc, DSP và phần phát nhạc cuộn cùng một trục như các tab nội dung khác; thanh tab dưới vẫn cố định.

## Kiểm thử
- Đã rà soát thay đổi mã nguồn và cấu trúc Compose.
- Chưa chạy được Gradle build trong môi trường đóng gói này vì dự án không kèm Gradle wrapper và môi trường không có lệnh `gradle`.
