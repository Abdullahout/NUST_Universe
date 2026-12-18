# NUST Universe — Native SwiftUI iOS App (`org.ficer.nustuniverse`)

Zero third-party dependencies. Targets **iOS 16.0+** using SwiftUI, MapKit, CoreLocation, PhotosUI, and Security (Keychain). Connects directly to `https://nust.ficer.org` and `https://nust-shuttles-default-rtdb.firebaseio.com`.

## Option 1 — Build & Upload on a Mac (Xcode 15/16+)
1. Copy the `ios-app` folder to a Mac and open `NUSTUniverse.xcodeproj` in Xcode.
2. Add your 1024×1024 PNG app icon into `NUSTUniverse/Assets.xcassets/AppIcon.appiconset`.
3. Select the **NUSTUniverse** target → **Signing & Capabilities** → select your Apple Developer Team (Automatic signing, Bundle ID `org.ficer.nustuniverse`).
4. Choose **Any iOS Device (arm64)** → **Product → Archive** → **Distribute App → App Store Connect** (uploads directly to TestFlight / App Store).

## Option 2 — Build Without a Mac (Cloud macOS CI: Codemagic or Xcode Cloud)
1. Push `ios-app/` to a private GitHub repository.
2. Connect the repo to **Codemagic** (free macOS M2 build minutes) or **GitHub Actions `macos-15`**.
3. Configure your App Store Connect API Key (`.p8`, Issuer ID, Key ID) and bundle ID `org.ficer.nustuniverse`.
4. Build & upload with `xcodebuild -project NUSTUniverse.xcodeproj -scheme NUSTUniverse -configuration Release archive` + `altool` / App Store Connect API.
