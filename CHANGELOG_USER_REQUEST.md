# VutaRide – cập nhật theo yêu cầu

## Các thay đổi
- Tab Thể thao: thêm đồng hồ thời gian thực và ngày/tháng/năm vào phần đầu trang, cạnh nhận diện VUTARIDE.
- Đổi nhãn chọn chế độ thành “PHƯƠNG TIỆN / HÌNH THỨC HOẠT ĐỘNG”.
- Trình duyệt bản đồ: chuẩn hóa `maps.google.com` và các URL có/không có giao thức sang endpoint Google Maps chính thức trên `www.google.com`; tìm kiếm địa chỉ dạng văn bản trực tiếp trong Google Maps.
- Nhiên liệu: thêm chỉ số hiệu suất km/L tính từ các lần đổ đầy bình liên tiếp; vẫn hiển thị mức tiêu hao L/100 km.
- Tài khoản: thêm nút “ĐĂNG XUẤT ỨNG DỤNG” có hộp xác nhận. Do bản hiện tại chưa có tài khoản VutaRide riêng, thao tác này đóng ứng dụng, không xóa dữ liệu và không đăng xuất Google Drive.
- Nhạc: cố định phần trình phát ở phía trên; chỉ vùng Audio Lab bên dưới cuộn độc lập.

## Lưu ý
- Chỉ số km/L cần tối thiểu hai lần ghi nhận đổ đầy bình có số km đồng hồ hợp lệ để tính mức tiêu hao thực tế giữa hai lần đổ đầy.
- Bản cập nhật đã chỉnh sửa mã nguồn Kotlin. Môi trường thực hiện không có Gradle/Android SDK để chạy build APK hoặc kiểm thử trên thiết bị; vui lòng mở dự án bằng Android Studio và chạy Gradle Sync/Build trước khi cài đặt.
