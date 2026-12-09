<p align="center">
  <img src="art/cybermux_banner_1280x640.png" alt="CyberMux — Universal Media Downloader" width="100%" />
</p>

<h1 align="center">CyberMux</h1>

<p align="center">
  <a href="https://github.com/arjeyproject/CyberMux-Downloader/releases/latest"><img src="https://img.shields.io/github/v/release/arjeyproject/CyberMux-Downloader?color=FF6B00&label=Release&logo=github" alt="Release" /></a>
  <a href="https://github.com/arjeyproject/CyberMux-Downloader/actions/workflows/ci-audit.yml"><img src="https://img.shields.io/github/actions/workflow/status/arjeyproject/CyberMux-Downloader/ci-audit.yml?branch=main&label=CI&logo=github" alt="CI" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Engine-yt--dlp%20%2B%20FFmpeg%20%2B%20aria2c-FF6B00" alt="Engine" />
  <img src="https://img.shields.io/badge/License-MIT-blue" alt="License" />
</p>

<p align="center"><b>دانلودر همگانی رسانه برای اندروید — سریع، دوزبانه، مالتی‌پلکِس</b><br/>Universal high-speed media downloader for Android — bilingual (English LTR &amp; Persian RTL)</p>

---

## 📥 Download / دانلود

> **Grab the latest signed APK from the [Releases page](https://github.com/arjeyproject/CyberMux-Downloader/releases/latest):**
>
> | Artifact | Best for |
> | :--- | :--- |
> | `CyberMux-vX.Y.Z-arm64-v8a.apk` | Modern 64-bit phones (**recommended**) |
> | `CyberMux-vX.Y.Z-armeabi-v7a.apk` | Legacy 32-bit devices |
> | `CyberMux-vX.Y.Z-x86_64.apk` | Emulators & x86 tablets |
> | `CyberMux-vX.Y.Z-universal.apk` | All ABIs bundled |
> | `CyberMux-vX.Y.Z.aab` | Play Store / sideload tooling |
> | `SHA256SUMS.txt` | Verify your download |
>
> **فارسی:** آخرین نسخه را از صفحه [Releases](https://github.com/arjeyproject/CyberMux-Downloader/releases/latest) دانلود کنید؛ فایل پیشنهادی برای اکثر گوشی‌ها نسخه‌ی `arm64-v8a` است. پیش از نصب،checksum فایل را با `SHA256SUMS.txt` تطبیق دهید و اجازه‌ی «نصب از منابع ناشناس» را برای مرورگر خود فعال کنید.

- **Official YouTube:** [@cybermux](https://youtube.com/@cybermux)
- **Official Telegram:** [@cyber_mux](https://t.me/cyber_mux)

## ⚡ Key Capabilities

- **1,000+ Site Universal Engine:** Powered by `yt-dlp` with bundled `FFmpeg` post-processing and `aria2c` 16-connection acceleration, plus direct HTTP/HTTPS stream fallback (`.mp4`, `.m3u8`, `.mpd`, `.webm`, `.mp3`).
- **Format & Post-Processing:** Video (`4K/2160p`, `1440p`, `1080p60`, `720p`, `480p`, `360p` in MP4/MKV/WEBM), Audio (`MP3 320kbps`, `M4A`, `OPUS`, `FLAC`), custom stream selector, playlist batch downloads, thumbnail/metadata/subtitle embedding, chapter splitting, SponsorBlock segment removal, and sanitized power-user CLI args.
- **Smart Ingestion:** One-tap Paste, Smart Clipboard Detector banner, and transparent Android Share Sheet (`ACTION_SEND`) Quick Download Bottom Sheet overlay.
- **Resilience & Privacy:** Android 14/15 `dataSync` Foreground Service + WorkManager queue recovery, Scoped Storage (`MediaStore`) sync, in-app `yt-dlp` Stable/Nightly self-updater, validated HTTP/SOCKS5 proxy support, AES-256-GCM encrypted WebView Cookie Manager, Incognito Mode, NSFW thumbnail blur mask, and Biometric/PIN-locked `.nomedia` Private Vault with built-in **Media3 (ExoPlayer)** playback.
- **Obsidian Black & Cyber Orange UI:** AMOLED Night (default), Dark, Light, and System animated themes; `Plus Jakarta Sans`, `Vazirmatn`, and forced-LTR `JetBrains Mono` telemetry typography; custom Canvas liquid progress, real-time speed sparklines, shimmer loaders, and Lottie animations.

## 🏗 Tech Stack

**Kotlin · Jetpack Compose · Material 3 · Hilt · Room · WorkManager · Media3 · junkfood02/youtubedl-android** (`yt-dlp`, `FFmpeg`, `aria2c` native binaries)

## 🔨 Building Locally (Android Studio Ladybug+)

1. Open the project in **Android Studio Ladybug** or newer with **JDK 17+**.
2. Sync Gradle (`File -> Sync Project with Gradle Files`).
3. Run the debug build:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Run all JVM & Robolectric unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. Run Android Lint:
   ```bash
   ./gradlew :app:lintDebug
   ```

## 🔐 Release Signing & GitHub Actions Secrets Setup

Release artifacts are built and signed automatically by `.github/workflows/release.yml` whenever a version tag (`v*.*.*`) is pushed or manually triggered via **workflow_dispatch**. If the signing secrets are absent, the workflow still publishes **debug-signed** APKs so a release is always available; add the secrets below to switch to production signing.

### 1. Generate an Upload Keystore Locally
```bash
keytool -genkeypair -v \
  -keystore cybermux-upload.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```
> **Security Note:** Never commit `*.jks`, `*.keystore`, or `keystore.properties` to Git. The only exception is `debug.keystore` (standard public Android debug credentials), which is committed so CI builds can sign debug artifacts.

### 2. Encode the Keystore to Base64
```bash
base64 -w 0 cybermux-upload.jks > keystore.b64
```
*(On macOS: `base64 -i cybermux-upload.jks | tr -d '\n' > keystore.b64`)*

### 3. Add GitHub Repository Secrets
Navigate to **GitHub Repository -> Settings -> Secrets and variables -> Actions** and create:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Single-line Base64 contents of `cybermux-upload.jks` |
| `KEYSTORE_PASSWORD` | Keystore store password |
| `KEY_ALIAS` | Key alias (`upload`) |
| `KEY_PASSWORD` | Key password |

### 4. Build Split APKs & AAB Locally (Optional)
```bash
export KEYSTORE_PATH="/absolute/path/to/cybermux-upload.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

# Split APKs (arm64-v8a, armeabi-v7a, x86_64, universal)
./gradlew :app:assembleRelease -PenableAbiSplits=true

# Signed Android App Bundle (AAB)
./gradlew :app:bundleRelease
```

## 🚀 Triggering an Automated GitHub Release
```bash
git tag v1.0.1
git push origin v1.0.1
```
GitHub Actions will automatically run Unit Tests + Android Lint, sign all Split APKs and the AAB, compute `SHA256SUMS.txt`, shred the temporary keystore, and publish a GitHub Release with structured commit notes.

## 📄 License

Released under the [MIT License](LICENSE).
