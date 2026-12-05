# VutaRide 3.1.1 – BikeTrace Map Recovery & Map System

## Nguồn kiểm tra
- Dự án đích: `VutaRide_AndroidStudio_3.1.0_Full_Integration.zip`
- APK tham chiếu: `com.slydroid.biketrace.apk` (đã kiểm kê 954 entry)
- APK có `play-services-maps.properties`, `res/raw/map_in_retro.json`, các tài nguyên `ic_map_default`, `ic_map_osm1`, `ic_map_osm2`, `ic_map_satellite`, `ic_map_terrain`, `ic_map_custom1`, `ic_map_custom2`, `viewpager_history_maps.xml` và các ảnh trạng thái GPS.
- APK là gói đã biên dịch; không có Kotlin source trực tiếp để chép lại thuật toán. Không tuyên bố phục hồi nguyên vẹn mã nguồn/logic độc quyền.

## Đã tích hợp vào VutaRide
1. Bản đồ đường phố OSM (MAPNIK).
2. Lớp bản đồ xe đạp CyclOSM.
3. Lớp địa hình OpenTopoMap.
4. Lớp vệ tinh Esri World Imagery với URL tile theo đúng thứ tự ArcGIS `{z}/{y}/{x}`.
5. Lớp OSM Humanitarian (HOT).
6. Lựa chọn lớp bản đồ được lưu trong SharedPreferences.
7. Giữ các khả năng có sẵn: GPS hiện tại, vẽ tuyến ghi nhận, vẽ tuyến điều hướng, định vị lại, dẫn đường và TTS tiếng Việt, cảnh báo lệch tuyến.
8. Lịch sử hành trình phát lại đường GPS trên bản đồ và dùng lớp bản đồ đã chọn gần nhất.
9. Màn hình SOS hiển thị bản đồ xem trước vị trí GPS; liên kết vị trí chia sẻ vẫn dùng tọa độ.
10. Giữ nhập MBTiles và cache tile osmdroid sẵn có; thêm tài nguyên ảnh trạng thái GPS từ APK BikeTrace.

## Offline
- Có thể nhập tệp MBTiles do người dùng có quyền sử dụng; khi bật Offline, ứng dụng ngắt tải tile mạng và hiển thị MBTiles/cache đã có.
- Chưa có công cụ tải một vùng bản đồ trực tiếp trong ứng dụng. Không tự động tải hàng loạt tile OSM/CyclOSM/OpenTopoMap vì phải tuân thủ chính sách máy chủ, giới hạn tải và attribution của từng nhà cung cấp.
- Để dùng offline theo khu vực, hiện tại cần chuẩn bị MBTiles hợp pháp từ nguồn cho phép tải offline rồi nhập vào VutaRide.

## Các điểm cần kiểm tra trước phát hành
- Chạy Gradle assembleDebug/assembleRelease trên máy có Android SDK và mạng tải dependencies.
- Kiểm thử tile provider ở thiết bị thật; dịch vụ tile bên thứ ba có thể đổi endpoint/chính sách.
- Xác minh quyền sử dụng/attribution và điều khoản Esri, OpenTopoMap, CyclOSM, OSM HOT.
- Kiểm thử offline MBTiles theo từng vùng/zoom.
- Kiểm thử định vị SOS, quyền vị trí, chia sẻ live với backend thực tế.

## Trạng thái xác nhận
Mã nguồn đã được chỉnh sửa và đóng gói. Chưa xác nhận Gradle build hoặc thử nghiệm trên thiết bị; gói này không được mô tả là APK đã biên dịch.
