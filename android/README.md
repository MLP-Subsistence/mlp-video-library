# Native Android library

This local Android implementation follows the SwiftUI iOS library at repository commit `f87a1bbb8f0b8be93465ae73a2cdc755721717fb`.
The original Android WebView source was unavailable, so this is a newly reconstructed Android project, not a modification of recovered Android source. The web and iOS source now also include the shared Image Diaries submenu hierarchy.

## Included

- Native Library and Search tabs, iOS language cards and format rows, matching artwork and six-language text.
- Language → format → native clip list with inline YouTube/direct-video player, Next Clip and automatic advance.
- Search by language and format, plus matching iOS search fields.
- Read-only live catalog with private on-device cache, retry and offline catalog messaging.
- In-app Educator Studio browser with external-link handling and file chooser.
- Native Back navigation, system-bar/keyboard insets, dark theme and fullscreen clip playback.

Image Diaries has General Marketplace Literacy and Vocations submenus. Online
clips are consolidated into General Marketplace Literacy with 21-* numbering.
Empty format/group cards are omitted. Spanish has separate Latin America and
Bolivia trees. All three clients share the six-language wording and verified
catalog; the native app also bundles metadata for first-launch offline browsing.

The debug package is **`com.mlpmobile.preview`**, labeled **MLP Library · Local**.
The production package remains **`com.mlpmobile`**, version **3.1.0 (12)**.
Release signing uses the existing upload key through `MLP_UPLOAD_STORE_FILE`,
`MLP_UPLOAD_STORE_PASSWORD`, `MLP_UPLOAD_KEY_ALIAS`, `MLP_UPLOAD_KEY_PASSWORD`.
`bundleRelease` refuses to run without all four variables. Never commit keys or
passwords. The release upload certificate must match the existing Play app.

## Build on Windows

Requires Java 17+ (Android Studio's JBR works), Android SDK platform 36, and network access for Gradle dependencies on a clean machine.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\uwish\AppData\Local\Android\Sdk'
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

To resync shared artwork/dictionary after an approved iOS asset change:

```powershell
python scripts/sync_ios_assets.py
```

The catalog endpoint is `https://marketplaceliteracyapp.org/api/mobile/catalog`. It is read-only; no database credentials are needed. Video playback and Studio require internet. Cached catalog does not download videos.

## Emulator flow check

Install the app and `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`, then run:

```powershell
adb shell am instrument -w -r com.mlpmobile.preview.test/android.test.InstrumentationTestRunner
```

The flow test exercises the bundled release catalog, language/format navigation, inline player creation, search empty state and French labels. This does not certify every video, physical devices, or authenticated Studio uploads.

Implementation references: [Android WebView](https://developer.android.com/reference/android/webkit/WebView), [YouTube embedded player identity](https://developers.google.com/youtube/terms/required-minimum-functionality), and [YouTube IFrame API](https://developers.google.com/youtube/iframe_api_reference).
