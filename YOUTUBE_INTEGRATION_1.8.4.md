> Superseded by VutaRide 2.1.3: the current YouTube experience is the official mobile website in WebView and does not require YOUTUBE_API_KEY for normal browser use.

> Superseded by VutaRide 2.1.3: the current YouTube experience is the official mobile website in WebView and does not require YOUTUBE_API_KEY for normal browser use.

# VutaRide 1.8.4 — YouTube Integrated Edition

## Phạm vi

Bản nâng cấp thêm một tab YouTube riêng trong VutaRide, giữ nguyên các tab đạp xe, bản đồ, phân tích, lịch sử, xe đạp, nhạc local/DSP, Bluetooth và cài đặt.

### Đã tích hợp trong mã nguồn
- Tìm kiếm YouTube Data API v3 theo video, kênh và playlist.
- Phát video/playlist bằng YouTube Embedded IFrame Player trong WebView; giữ nguyên UI/controls/branding do YouTube cung cấp.
- Lưu/bỏ lưu video cục bộ trên thiết bị.
- Theo dõi/bỏ theo dõi kênh cục bộ; tải video mới từ uploads playlist của các kênh đó.
- Tự làm mới danh sách kênh khi mở tab và định kỳ 6 giờ khi tab đang mở; có nút cập nhật thủ công.
- Không đưa audio YouTube vào Media3/DSP và không cung cấp tải video, tách âm thanh hay phát nền.

## Cấu hình bắt buộc

1. Tạo project trong Google Cloud Console.
2. Bật **YouTube Data API v3**.
3. Tạo API key và giới hạn key cho Android app `com.vutaride.app` cùng SHA-1 certificate phù hợp; chỉ cho phép YouTube Data API v3.
4. Thêm dòng sau vào `local.properties` ở thư mục gốc (không commit file này):

```properties
YOUTUBE_API_KEY=YOUR_YOUTUBE_DATA_API_KEY
```

5. Sync Gradle, build và chạy ứng dụng. Nếu key trống, tab YouTube vẫn hiển thị nhưng tìm kiếm/cập nhật dữ liệu báo cần cấu hình key.

## Cần hoàn tất trước khi gọi là bản phát hành đầy đủ

- Đăng nhập Google/YouTube OAuth 2.0 và đồng bộ subscriptions/playlist cá nhân cần OAuth Client ID, SHA-1, cấu hình consent screen và kiểm thử xác minh ứng dụng của chủ sở hữu. Không thể tạo thông tin xác thực thay cho chủ tài khoản/project nên chưa bật đăng nhập tài khoản trong bản mã nguồn này.
- Tìm kiếm hiện lấy trang kết quả đầu tiên; phân trang tiếp theo và chi tiết kênh/playlist nâng cao là phần mở rộng kế tiếp.
- Làm mới kênh tự động chỉ chạy khi tab Kênh theo dõi đang mở; thông báo nền khi app đóng cần WorkManager và cấu hình notification riêng.
- Phải kiểm thử trên thiết bị Android thực tế, bao gồm WebView, app signing identity, phát video, quota API và mạng di động/Wi-Fi.

## Tuân thủ YouTube

Không tải/cache nội dung nghe nhìn, không tách audio/video, không phát trong background player, không chặn quảng cáo hoặc thay đổi player. Video phải được xem trong player nhúng chính thức với các chức năng/branding của YouTube.

## Pháp lý và phát hành

Trước khi phát hành rộng rãi, chủ ứng dụng cần bổ sung màn hình/chính sách quyền riêng tư của VutaRide, liên kết Điều khoản dịch vụ YouTube và Google Privacy Policy, cơ chế người dùng chấp thuận, cùng quy trình xóa dữ liệu đã lưu. Các yêu cầu này thuộc chính sách YouTube API; tài liệu kỹ thuật này không thay thế việc rà soát tuân thủ.
