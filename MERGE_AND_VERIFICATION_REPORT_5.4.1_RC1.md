# VutaRide 5.4.1 Professional Stable – RC1 Merge & Verification Report

## Nguồn đầu vào
- `VutaRide_5.4.0_MERGED.zip` (mã nguồn gốc)
- `VutaRide_5.4.0_REVIEWED_FIXED.zip` (nền tảng đã rà soát)
- `VutaRide_5.4.0_Background_Safety_Upgrade.zip` (các thay đổi đề xuất về BLE/GATT và kiểm thử)

## Quyết định hợp nhất
Bản RC1 được dựng trên toàn bộ cây mã nguồn của `REVIEWED_FIXED`, nhằm giữ các chỉnh sửa Compose/WebView/icon/Manifest đã có và không làm mất các tài liệu, cấu hình, mã nguồn còn lại.

Đã đưa version lên `versionCode = 77`, `versionName = "5.4.1-rc1"` và đổi tên root project cho khớp gói.

### Thay đổi từ Background Safety được giữ lại
Không cherry-pick các thay đổi mã nguồn của gói Background Safety vào RC1 vì:
- `BleSensorScanner.kt` của gói Safety bỏ kiểm tra `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT` và bỏ xử lý `SecurityException`; giữ bản Reviewed Fixed/original có guard quyền và xử lý trường hợp quyền bị thu hồi.
- `MainActivity.kt` của gói Safety đổi các catch cụ thể `SecurityException` thành catch rộng `Exception`; không giữ vì làm mất phân biệt lỗi và không đem lại lợi ích an toàn rõ ràng.
- `SensorGattManager.kt` đổi hằng số trả về thành `BluetoothGatt.GATT_SUCCESS`; giá trị tương đương về mục đích với `BluetoothStatusCodes.SUCCESS` trong nhánh API 33+, nhưng không sửa lỗi đã chứng minh nên giữ bản đã rà soát.
- `RouteNavigationMathTest.kt` đổi kỳ vọng `headingLabel(-90.0)` từ `Tây` sang `Đông`. Hàm `headingLabel` chuẩn hóa góc về [0, 360), nên -90° thành 270° và nhãn đúng theo bảng hướng hiện tại là `Tây`. Vì vậy không lấy thay đổi test sai này.

Báo cáo Background Safety mô tả giám sát dừng lâu trong `RideTrackingService`, nhưng diff thực tế giữa gói gốc và gói Safety không cho thấy phần triển khai service đó được thêm mới; không ghi nhận đây là tính năng mới trong RC1.

## Các thay đổi có trong nền Reviewed Fixed
- Dùng icon AutoMirrored cho DirectionsBike và mũi tên điều hướng trong YouTubeScreen.
- Dùng lambda progress API mới của LinearProgressIndicator.
- Thay Divider bằng HorizontalDivider.
- Dùng offset dạng lambda.
- Bỏ `WebSettings.databaseEnabled` đã lỗi thời.
- Thay PreferenceManager deprecated bằng SharedPreferences có tên tương ứng `${packageName}_preferences`.
- Bổ sung monochrome adaptive launcher icon và bỏ khai báo roundIcon trùng lặp.

## Kiểm tra đã thực hiện trong phiên này
- Đã giải nén thành công cả 3 ZIP.
- Đã so sánh SHA-256 từng file sau khi chuẩn hóa thư mục gốc.
- Đã xác định các file thay đổi giữa ba gói.
- Đã xác nhận nội dung kiểm tra hướng -90° bằng cách đọc trực tiếp `headingLabel` và bảng `compassLabels`.
- Đã xác nhận các guard quyền BLE trong bản RC1 vẫn còn nguyên từ bản Reviewed Fixed.
- Đã kiểm tra cú pháp XML của Manifest và adaptive icon bằng XML parser.
- Đã kiểm tra tính toàn vẹn ZIP sau khi đóng gói.

## Chưa thể xác nhận
Môi trường đóng gói không có Gradle executable, Gradle wrapper trong dự án hoặc Android SDK được cấu hình. Do đó chưa chạy được:
- `testDebugUnitTest`
- `lintDebug`
- `assembleDebug`

Các kết quả 38/38 unit test và BUILD SUCCESSFUL được ghi trong diagnostics trước đây là của bản đầu vào, không phải kết quả build/test của RC1. RC1 chưa được xác nhận trên thiết bị thật.

## Kiểm thử bắt buộc trước phát hành
1. Mở dự án bằng Android Studio với JDK 17 và Android SDK phù hợp.
2. Chạy `testDebugUnitTest`, `lintDebug`, `assembleDebug`.
3. Kiểm tra Android 12–16: cấp/thu hồi quyền BLE, scan, connect, disconnect và tắt Bluetooth khi đang chạy.
4. Kiểm tra GPS foreground khi đổi tab, khóa màn hình, mất GPS và kết thúc chuyến đi.
5. Kiểm tra bản đồ online/offline, WebView/YouTube, phát âm thanh và khôi phục trạng thái.

## Kết luận
Đây là **Release Candidate 1**, không phải bản phát hành đã chứng minh ổn định. Các thay đổi không an toàn hoặc không đúng trong gói Background Safety đã được loại khỏi nhánh hợp nhất. Không tuyên bố build/test pass sau khi chỉnh sửa.
