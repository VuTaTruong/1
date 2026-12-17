# VutaRide 5.2.0 – Voice & Safety

## New in this release
- Vietnamese voice-command entry point in the home header.
- Runtime microphone permission is requested only after the user taps the voice control.
- Recognized commands open Ride, Map, Safety, Music and Dashboard tabs, or show current ride status.
- Voice routing is deliberately limited to navigation/read-only actions; it cannot start, pause, stop a ride or send an SOS message.
- Added a pure Kotlin command router and unit tests.

## Voice commands
- “Mở bản đồ”
- “Mở nhạc”
- “Mở an toàn” / “Mở trung tâm an toàn”
- “Mở dashboard” / “Mở bảng điều khiển”
- “Mở thể thao” / “Mở hành trình”
- “Đọc trạng thái”

Speech recognition is provided by an installed Android speech-recognition service and may require network access depending on the device. The app does not continuously listen in the background.

## Version
- versionCode: 74
- versionName: 5.2.0

## Validation
ZIP integrity and XML parsing are checked during packaging. Android/Compose compilation and device-level speech recognition still require an Android SDK/Gradle environment and a physical or virtual device.
