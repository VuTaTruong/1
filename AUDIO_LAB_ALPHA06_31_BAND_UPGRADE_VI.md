# VutaRide 5.6.0 Alpha 06 – Audio Lab / 31-band EQ

## Nội dung nâng cấp mã nguồn
- Nâng Graphic EQ từ tối đa 20 lên 31 dải, phủ 20 Hz–20 kHz.
- Giữ lựa chọn 10-band và 20-band; bổ sung 31-band. Các lựa chọn dùng các tâm tần số tương ứng trong lưới 31 dải.
- DSP tạo bộ lọc peaking riêng cho từng dải đang hoạt động; giới hạn gain mỗi dải -12 đến +12 dB.
- Mở rộng vùng lưu EQ lên 31 giá trị; dữ liệu EQ cũ 10/20 dải được đọc tương thích và phần thiếu được điền 0 dB.
- Các preset hiện có được nội suy sang lưới 31 dải để không làm mất đường cong âm sắc.
- Bổ sung nút FLAT để đưa EQ về 0 dB và preamp về 0 dB.
- Giữ lại preamp, X-Bass, Crystalizer, AGC/limiter, stereo virtualizer, reverb, volume riêng và DJ MAX.

## Lưu ý kỹ thuật
- 31-band Graphic EQ là EQ theo tần số cố định; chưa phải Parametric EQ có chỉnh Q/bandwidth và tần số tự do.
- AGC/limiter và auto-headroom vẫn được dùng để kiểm soát đỉnh, nhưng không thể bảo đảm loa/tai nghe không méo ở mọi mức âm lượng.
- Mức âm lượng tối đa vẫn phụ thuộc volume hệ thống, DAC, ampli và loa/tai nghe.
- Cần build Gradle, kiểm tra Kotlin compile, kiểm thử nghe A/B và đo méo/clip trên thiết bị Android thật trước khi phát hành.
