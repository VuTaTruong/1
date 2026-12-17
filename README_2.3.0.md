# VutaRide Android 2.3.0 — Sport Pro Navigation

Open the `VutaRide_Android_2_0` folder in Android Studio.

## Local setup
1. Create `local.properties` in the project root with your local Android SDK path, for example `sdk.dir=C:/Users/<user>/AppData/Local/Android/Sdk`.
2. Use JDK 17 and Android SDK 35.
3. Sync Gradle and build the debug APK.
4. Configure Google OAuth / Drive API only if you want Drive backup. YouTube Browser mode does not require a YouTube Data API key.

## Offline maps
In the Map & Navigation tab, tap **NHẬP MBTILES** and select a compatible `.mbtiles` file. The file is copied into osmdroid's app-private map directory. Turn **OFFLINE** on to stop network tile requests. Only use map archives you are licensed to store offline; public OSM tile servers do not permit bulk prefetching.

## Voice navigation and safety
Load or calculate a route, start recording, and allow Android's Vietnamese text-to-speech voice if installed. The app can announce approximate left/right turns from route geometry, warn when off-route, and provide a configurable speed-threshold reminder. GPS accuracy warnings are shown when reported accuracy is over 50 metres.

## Validation
The source package has not been compiled into an APK or tested on a physical Android device in this environment. Build and test all hardware/network features on your target phone before release.
