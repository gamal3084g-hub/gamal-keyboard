# Gamal Keyboard

Gamal Keyboard is a standalone Android input method with English QWERTY and Arabic 101 layouts, editable themes, emoji, optional sound and vibration, and local-only preferences.

## Requirements

- Windows 10 or 11
- Android Studio (current stable release)
- Android SDK Platform 34 and Android SDK Build-Tools 34
- JDK 17 (Android Studio's bundled JBR works)
- Gradle downloads the Android Gradle Plugin, Kotlin plugin, AndroidX, and Lottie dependencies on the first build

This project is in its own `gamal-keyboard` folder and does not replace the repository's existing Android app. Open this folder, not the repository root or the `android` folder, in Android Studio.

## Build a signed release APK from Windows PowerShell

1. Install Android Studio. In **Tools → SDK Manager**, install **Android 14.0 (API 34)** and **Android SDK Build-Tools 34**. In Android Studio's **Settings → Build, Execution, Deployment → Build Tools → Gradle**, use the embedded JDK (JDK 17).
2. Open PowerShell in this `gamal-keyboard` directory. If Android Studio is installed in its default location, set the SDK path for this terminal:

   ```powershell
   $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
   $env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
   ```

3. Build the release APK:

   ```powershell
   .\gradlew.bat assembleRelease
   ```

   The first build needs an internet connection to download build dependencies. The keyboard itself has no `INTERNET` permission and does not connect to the internet.

4. The APK is written to:

   ```text
   app\build\outputs\apk\release\app-release.apk
   ```

   To install it through Android Debug Bridge, enable **Developer options → USB debugging** on the phone, connect it over USB, approve the phone's debugging prompt, and run:

   ```powershell
   & "$env:ANDROID_HOME\platform-tools\adb.exe" devices
   & "$env:ANDROID_HOME\platform-tools\adb.exe" install -r ".\app\build\outputs\apk\release\app-release.apk"
   ```

   Alternatively, copy `app\build\outputs\apk\release\app-release.apk` to the phone, open it in a file manager, and approve **Install unknown apps** for that file manager if Android asks.

### Release signing

For a convenient local build, `assembleRelease` is signed with the Android development debug key when no release-key properties are supplied. This makes the APK installable, but **the debug key is not suitable for publishing or distributing updates**.

For a real release, create and safeguard your own keystore (do not commit it), then pass all four values to Gradle:

```powershell
keytool -genkeypair -v -keystore "$HOME\gamal-keyboard-release.jks" -alias gamal-keyboard -keyalg RSA -keysize 2048 -validity 10000
notepad "$HOME\.gradle\gradle.properties"
```

Create the `.gradle` folder under your home directory if it does not exist. Add these entries to that **user-level** `gradle.properties` file, replacing the example values with your own:

```properties
KEYSTORE_FILE=C:/Users/YOUR_WINDOWS_USER/gamal-keyboard-release.jks
KEYSTORE_PASSWORD=your-private-store-password
KEY_ALIAS=gamal-keyboard
KEY_PASSWORD=your-private-key-password
```

Then build as usual with `.\gradlew.bat assembleRelease`. Keep the keystore and this user-level file private. The build rejects partially supplied signing configuration instead of silently falling back to the debug key.

## Enable and select Gamal Keyboard

1. Install the APK and open **Gamal Keyboard** from the phone's app launcher.
2. Tap **Open keyboard settings**. In Android's **On-screen keyboard** or **Manage keyboards** screen, enable **Gamal Keyboard** and confirm Android's IME warning.
3. Return to the app and tap **Select keyboard**, or focus a text field and use the keyboard selector button in the navigation bar. Choose **Gamal Keyboard**.
4. On Android 12 and newer, keyboard management is in **Settings → System → Keyboard → On-screen keyboard** (the exact labels vary by phone). Android 13 and 14 may also show an input-method picker button near the bottom navigation area while a text field is focused.
5. From the keyboard, tap **ع / EN** to switch languages. Open **Gamal Keyboard** settings to change themes, sounds, vibration, keyboard height, and preferred language.

## Features and privacy

- English QWERTY and Arabic 101, shift/caps lock, long-press letter alternatives, punctuation, and editor-aware enter actions.
- Emoji picker categories: smileys, animals/nature, food, activities, travel/places, and symbols.
- Twelve bundled themes. Theme selections update an open keyboard immediately. Animated backgrounds include Lottie, animated gradients/particles, and a slowly scrolling vector image.
- Four generated sound packs, plus optional raw sound resources named `sound_<pack>_<event>` (where event is `key`, `space`, `backspace`, or `enter`). Sounds use the device media stream. Vibration strength, sound, and haptics are configurable.
- Only the Android `VIBRATE` permission is declared. There is no `INTERNET` permission. Keystrokes and editor contents are never logged, saved, or transmitted; SharedPreferences contains only keyboard settings.
- Contact links open WhatsApp or Telegram outside the keyboard app.
