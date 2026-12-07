# Marketplace Literacy native iOS app

This folder contains the native SwiftUI learning app for Marketplace Literacy.

The public library uses native SwiftUI language/version cards, video-style rows,
Image Diaries topic menus, searchable native video lists, and inline playback.
The website is not embedded as the library. WebKit is limited to YouTube playback;
Educator Studio opens the existing portal in a Safari sheet.

The six-language dictionary is shared with web and Android. Spanish has separate
Latin America and Bolivia trees. Online videos are part of the general Image
Diaries list, numbered 21-1 onward; empty Global/Online cards are omitted.
The bundled metadata catalog supports first-launch offline browsing and is
refreshed from the live catalog. Video playback still requires internet.
Existing private learner data remains on device.

## App Store identifiers

- App Store app: Marketplace Literacy App
- Apple ID: `6797343611`
- Bundle ID: `org.marketplaceliteracy.app`
- Version: `1.1.2`
- Next prepared build number: `15` (verify against App Store Connect before upload)

## Why this uses XcodeGen

The current development machine is Windows. Apple requires macOS/Xcode for iOS archive, signing, and upload. To keep the project reproducible without owning a Mac, this folder uses `project.yml` with XcodeGen. A macOS cloud runner can generate the `.xcodeproj` and archive the app.

## Local build on a Mac

```bash
brew install xcodegen
cd ios
./scripts/generate-app-icons.sh
xcodegen generate
open MarketplaceLiteracyApp.xcodeproj
```

In Xcode:

1. Select the `MarketplaceLiteracyApp` target.
2. Set the Apple Developer team.
3. Confirm bundle ID `org.marketplaceliteracy.app`.
4. Archive.
5. Upload to App Store Connect.

## Cloud build

Use the GitHub Actions workflow at `.github/workflows/ios-app-store.yml`, or mirror the same commands in Codemagic/Bitrise.

Signing/upload still requires Apple credentials stored as secure secrets. Do not commit certificates, private keys, API keys, provisioning profiles, or passwords.
