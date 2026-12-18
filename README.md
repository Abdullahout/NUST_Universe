# NUST Universe

Campus companion app for NUST H-12, Islamabad.

![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS-3DDC84?style=flat-square&logo=android&logoColor=white)
![Backend](https://img.shields.io/badge/Backend-Node.js-339933?style=flat-square&logo=nodedotjs&logoColor=white)
![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)

## Overview

NUST Universe consolidates daily campus utilities for students at the National University of Sciences & Technology (H-12 Campus, Islamabad) across Android, iOS, and a Node.js backend.

## Core Modules

- **Shuttles:** Real-time campus shuttle tracking, route visibility, and seat availability prediction across H-12.
- **Cibo:** Verified campus cafeteria menus, prices, and ratings.
- **Community:** Verified NUST student discussions with passwordless OTP sign-in and moderation tools.
- **Clubs & Societies:** Student society updates, events, and campus announcements.
- **Marcas:** Directory of campus spots and landmarks across H-12.

## Repository Structure

- `app/`: Native Android application (Kotlin, Jetpack Compose, Material 3, Room, OSMDroid).
- `ios-app/`: Native iOS application (SwiftUI, MapKit, CoreLocation).
- `admin-portal/`: Zero-dependency Node.js backend API, shuttle engine, moderation portal, and web admin panel.

## Local Setup

### Android
1. Open the root directory in Android Studio.
2. Copy `.env.example` to `.env` if configuring optional keys.
3. For release signing, set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` via environment variables or `local.properties`.

### iOS
1. Open `ios-app/NUSTUniverse.xcodeproj` in Xcode 15+.
2. Select your Apple Developer Team under Signing & Capabilities.

### Backend & Admin Portal
```bash
cd admin-portal
node server.js
```
See `admin-portal/README.md` for configuration options.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).

## Author

**Abdullah Ahmad Yahya**  
BE Mechanical Engineering, SMME, NUST H-12  
[ficer.org](https://ficer.org) | [abdullah.yahya1947@gmail.com](mailto:abdullah.yahya1947@gmail.com)
