# urpwallet

A local-first personal finance tracker and budget planner built with a **shared Rust core**, a **Tauri v2 desktop app**, and a native **Kotlin / Jetpack Compose Android app**.

## Features

- **Local-First & Private**: SQLite database (WAL mode, foreign keys enabled) stored locally. Zero telemetry or tracking.
- **Security**: Argon2 PIN lock, balance masking, and biometric unlock on Android.
- **Money Management**: Multi-currency accounts, transactions & transfers with tags/filters, safe-to-spend calculation, budgets, recurring bills, debts, goals, shopping lists, and reports.
- **Sync & Portability**: Optional Google Drive sync (OAuth2, `drive.file` scope), JSON backup/restore, CSV import/export, and configurable DB location on desktop.
- **Themes & Integration**: Dark, Light, OLED/Midnight, and Emerald themes; system tray, autostart, and notifications on desktop.

## Monorepo Structure

```text
urpwallet/
├── crates/app-core/   # Shared Rust core (models, SQLite repos, business logic, UniFFI)
├── migrations/        # Embedded SQLite schema migrations (001–009)
├── desktop/           # Tauri v2 desktop app (src-tauri/ wrapper + src/ web UI)
├── android/           # Kotlin / Jetpack Compose Android app (calls app-core via UniFFI)
└── scripts/           # Helper scripts (build-android-core.sh)
```

## Downloads & Install

Download packages from [GitHub Releases](https://github.com/search4asraful/urpwallet/releases):

| Platform | Asset | Install |
| :--- | :--- | :--- |
| **Android** | `urpwallet-android.apk` | Sideload the APK on Android 8.0+ |
| **Windows** | `urpwallet-x86_64-setup.exe` | Run the installer |
| **Linux (deb)** | `urpwallet_<version>-1_amd64.deb` | `sudo apt install ./urpwallet_*_amd64.deb` |
| **Linux (AppImage)** | `urpwallet-x86_64.AppImage` | `chmod +x urpwallet-x86_64.AppImage && ./urpwallet-x86_64.AppImage` |
| **macOS** | `urpwallet-macOS.dmg` | Drag **urpwallet** into `/Applications` |
| **macOS (archives)** | `urpwallet-aarch64-apple-darwin.tar.xz` / `urpwallet-x86_64-apple-darwin.tar.xz` | Extract and run |

Verify downloads with the release checksum file:
```bash
sha256sum -c sha256.sum --ignore-missing
```

## Development

### Prerequisites

- **Rust** (2024 edition / 1.85+)
- **Linux desktop deps** (Ubuntu/Debian):
  ```bash
  sudo apt-get install -y build-essential pkg-config libssl-dev \
    libwebkit2gtk-4.1-dev libgtk-3-dev libayatana-appindicator3-dev librsvg2-dev \
    libfontconfig1-dev libfreetype6-dev libxkbcommon-dev libxkbcommon-x11-dev libwayland-dev
  ```
- **Android**: JDK 17, Android SDK/NDK (`ANDROID_HOME`, `ANDROID_NDK_HOME`), and `cargo-ndk`.

### Commands

```bash
# Shared core tests
cargo test -p app-core

# Desktop: check, run, or build release
cargo check -p urpwallet
cargo run -p urpwallet
cargo build --release -p urpwallet

# Android: generate Kotlin UniFFI bindings & cross-compile .so libs
# Outputs to android/app/src/main/kotlin/uniffi/app_core/ and jniLibs/ (arm64-v8a, armeabi-v7a, x86_64)
./scripts/build-android-core.sh

# Android: unit tests & debug APK
cd android && ./gradlew testDebugUnitTest
cd android && ./gradlew assembleDebug
```

## Data & Google Drive Sync

**Default desktop database paths** (changeable under **Settings > Database Location**):

| OS | Path |
| :--- | :--- |
| **Linux** | `~/.local/share/urpwallet/wallet.db` |
| **macOS** | `~/Library/Application Support/urpwallet/wallet.db` |
| **Windows** | `%LOCALAPPDATA%\urpwallet\wallet.db` |

**Cross-device sync (Desktop + Android):** Both apps store `urpwallet_backup_*.json` in `urpwallet_backups` on Google Drive using the `drive.file` scope, so they must share one Google Cloud project:

1. Create/select one project in [Google Cloud Console](https://console.cloud.google.com/) and enable the **Google Drive API**.
2. Add your Google email as a **Test User** on the OAuth consent screen.
3. Under **APIs & Services > Credentials**, create both an **Android** and a **Desktop app** OAuth 2.0 client ID in that project (desktop uses loopback `http://127.0.0.1:9008`).
4. In Desktop **Settings > Google Drive Sync**, enter the Desktop Client ID and Secret and click **Connect Google Drive** (accept the unverified app prompt and Drive file access).
5. Both apps can now see and restore each other's snapshots from Remote Backups.

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Core** | Rust (2024), SQLite (`rusqlite`, bundled, WAL mode), Argon2, SHA-256 |
| **Bridge** | UniFFI 0.28 + `cargo-ndk` |
| **Desktop** | Tauri v2 + HTML/CSS/JS |
| **Android** | Kotlin, Jetpack Compose, Material 3, WorkManager, AppAuth, Biometric |
| **Sync** | Google Drive API (OAuth2, `drive.file`) |

## License

[MIT](LICENSE)
