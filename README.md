# Focus Reminders

A minimalist Android reminder app for Pixel phones, built with **Kotlin**, **Jetpack Compose**, and **Room**. Designed for fast capture and loud, persistent alerts (30+ seconds).

## Features

- **Type to add** — large composer at the top; tap the field when you want the keyboard
- **Pick date & time** — date and time picker (defaults to 30 minutes from now)
- **Pick alert** — per-reminder alarm tone (**Auto** = system default) or any device alarm sound
- **Upcoming & Done** — active reminders sorted soonest-first; completed ones in a separate **Done** section (most recent on top)
- **Easy updates** — large done / edit / delete actions on each upcoming reminder
- **Clear feedback** — haptics and snackbars when you add, save, complete, or delete
- **Notes tab** — title + details (multiline bullets OK); no alarms; newest edits first
- **Gemini / agents** — AppFunctions to add reminders and notes on-device ([setup](docs/GEMINI_AGENT.md))
- **Loud alarms** — full-screen alert, vibration, looping alarm sound for at least 30 seconds
- **Reliable scheduling** — exact alarms, rescheduled after reboot

## Requirements

- [Android Studio](https://developer.android.com/studio) Ladybug (2024.2.1) or newer
- JDK 17 (bundled with Android Studio)
- A **Pixel** device or emulator running **Android 8.0+** (API 26+)

## Run on a Pixel phone

1. **Open the project**  
   In Android Studio: **File → Open** → select this folder (`android-reminders`).

2. **Sync Gradle**  
   Wait for the Gradle sync to finish. If the wrapper is missing, use **File → Sync Project with Gradle Files** or let Android Studio generate the wrapper.

3. **Enable USB debugging** on the Pixel  
   **Settings → About phone →** tap **Build number** 7 times → back → **Developer options → USB debugging**.

4. **Connect the phone** via USB (or use **Pair devices over Wi‑Fi** in Android Studio).

5. Select your Pixel in the device dropdown and click **Run** (green play button).

6. On first launch, allow:
   - **Notifications** (Android 13+)
   - **Alarms & reminders** (exact alarm) when prompted — required for on-time alerts

7. **Test an alert** — add a reminder for 1–2 minutes ahead, lock the phone, and wait for the full-screen alarm.

### Optional: install from terminal

With Android Studio’s SDK and `adb` on your PATH:

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home  # macOS Homebrew JDK 17
./gradlew :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.focusreminders/.MainActivity
```

Unit tests (Robolectric + JVM):

```bash
./gradlew :app:testDebugUnitTest
```

## Build a signed release APK

Release builds are **not debuggable**, use **R8 minification** + **resource shrinking**, and must be signed with your own keystore (never committed).

### 1. Create a keystore (one time)

From the project root:

```bash
keytool -genkeypair -v \
  -keystore release-keystore.jks \
  -alias focus-reminders \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Or use the helper script:

```bash
chmod +x scripts/create-release-keystore.sh
./scripts/create-release-keystore.sh
```

`release-keystore.jks` is listed in `.gitignore` — keep it backed up somewhere safe; you need the same file to publish updates.

### 2. Configure signing properties

```bash
cp keystore.properties.example keystore.properties
```

Edit `keystore.properties` with your real `storePassword`, `keyPassword`, and paths (defaults match the command above):

```properties
storeFile=release-keystore.jks
storePassword=your_store_password
keyAlias=focus-reminders
keyPassword=your_key_password
```

`keystore.properties` is gitignored. Do not commit passwords.

Signing is loaded from `app/signing.gradle` (standard Android Groovy pattern applied from `build.gradle.kts`).

### 3. Build the release APK

Use JDK 17 (Android Studio’s bundled JDK is fine). Set `JAVA_HOME` if `java` is not on your PATH.

```bash
cd /path/to/android-reminders
./gradlew :app:assembleRelease
```

Signed APK output:

```text
app/build/outputs/apk/release/app-release.apk
```

Install on a connected Pixel (optional):

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

If `assembleRelease` fails immediately, you likely have not created `keystore.properties` yet.

### Release vs debug

| | Debug | Release |
|---|--------|---------|
| Task | `assembleDebug` | `assembleRelease` |
| Output | `app/build/outputs/apk/debug/app-debug.apk` | `app/build/outputs/apk/release/app-release.apk` |
| Signing | Debug keystore (automatic) | Your `release-keystore.jks` |

## Project structure

| Area | Location |
|------|----------|
| UI | `app/src/main/java/com/focusreminders/ui/` |
| Alarms & notifications | `app/src/main/java/com/focusreminders/alert/` |
| Database | `app/src/main/java/com/focusreminders/data/` |

## Notes for Pixel / Do Not Disturb

Reminder notifications use the **alarm** audio stream and a high-importance channel so they stay audible. For best results, avoid restricting the app in **Battery** settings and allow **Alarms & reminders** in app permissions.

## Pixel Watch

Reminders can appear on a paired **Pixel Watch** via **notification mirroring** from the phone (install the app on the **phone only**—no watch APK required). The loud 30-second alarm and full-screen UI run on the phone; the watch shows the bridged notification and **Dismiss**. Setup, limitations, and a Wear OS roadmap: **[docs/PIXEL_WATCH.md](docs/PIXEL_WATCH.md)**.

## License

Private / personal use — adjust as you like.