# VutaRide 5.6.0 Professional Smart Safety — phạm vi tích hợp

## Nền tảng
- Dự án gốc: VutaRide 5.4.1 Professional Stable RC1.
- Mã nguồn Smart Safety: package `com.vutaride.app.protection` từ gói 5.5.0 Alpha.
- `applicationId`/`namespace`: `com.vutaride.app`; `minSdk=26`; `targetSdk=35`.
- `versionCode=79`; `versionName=5.6.0-alpha01`.

## Đã tích hợp vào cây mã nguồn
- 13 lớp Kotlin trong package `protection`.
- `SmsScamAnalyzerTest` (2 test case).
- AndroidX Core KTX 1.15.0.
- Khai báo `SpamCallScreeningService` với quyền hệ thống `BIND_SCREENING_SERVICE`.
- Tài nguyên chuỗi phục vụ caller/SMS/security audit.

## Bảo toàn
- Giữ nguyên mã nguồn nền 5.4.1 ngoài các thay đổi cấu hình Gradle và bổ sung khai báo service.
- Không thêm quyền SMS, đọc nhật ký cuộc gọi, danh bạ, device-admin hoặc default-SMS.
- Không tuyên bố có chuyển tiếp cuộc gọi SIM A→B, SOS thực tế, live location sharing, Smart Driving coordinator hay UI Security Center.

## Trạng thái xác minh
- Đã đối chiếu cây file, kiểm tra XML và kiểm tra bảo toàn checksum các file Kotlin nền.
- Chưa chạy Gradle build/Kotlin compile/unit tests/Lint/Android device tests vì gói nguồn nền không có Gradle Wrapper và môi trường hiện tại không có Android SDK.
- Đây là gói mã nguồn alpha để tiếp tục phát triển, không phải APK đã xác minh.

## Việc cần làm tiếp
1. Tạo UI onboarding và xin vai trò Call Screening có sự đồng ý.
2. Nối SMS analyzer qua luồng người dùng chủ động chia sẻ/dán nội dung.
3. Xây dựng coordinator Smart Driving dựa trên trạng thái chuyến đi.
4. Thiết kế SOS có đồng ý liên hệ, độ mới vị trí, retry/timeout và xác nhận gửi.
5. Nối mã hóa vào định dạng Drive backup hiện hữu và kiểm thử restore.
6. Build, test, lint, emulator và thiết bị thật trước phát hành.
