# Moe Clock

An Android home screen clock with 58 illustrated themes from [journey-ad/Moe-Counter](https://github.com/journey-ad/Moe-Counter). Preview each theme with your local time, then pin the one you like. Each widget remembers its own settings.

**[Download the latest APK](https://github.com/ghosvx/moe-clock/releases/latest)** · [Browse all 58 themes](docs/images/themes.png) · [Artwork credits](#artwork-credits)

<p align="center">
  <img src="docs/images/catalog.png" width="30%" alt="English theme picker with a live A-SOUL clock">
  <img src="docs/images/uk.png" width="30%" alt="Ukrainian interface with the Miku theme selected">
  <img src="docs/images/ru.png" width="30%" alt="Russian interface with Original New on a pink background">
</p>

## Add a clock

1. Install the APK from [Releases](https://github.com/ghosvx/moe-clock/releases). One APK covers Android 8.0 and newer on ARM and x86, both 32-bit and 64-bit.
2. Open **Moe Clock** and tap a theme. Use the search button to find a name, or tap a heart to save a favorite.
3. Tap **Customize** to choose a transparent, cream, pink or night background. Pick a 12-hour or 24-hour clock. For themes like Food, turn on **Time below artwork** to show the digits as well.
4. Tap **Add widget** and confirm placement. If your launcher requires manual placement, long-press an empty spot on the home screen and choose **Widgets → Moe Clock**.

Tap a placed widget to edit it. To resize it, long-press the widget and drag its handles if your launcher supports resizing.

## Language

Use the language button next to the heart to choose **English**, **Українська**, **Русский** or **System default**. On Android 13 and later, the choice also appears in Android’s app language settings. English is the fallback for other system languages.

## How it works

The app runs offline and requests no internet permission. A [Rust build tool](tools/src) turns each set of ten images into a color bitmap font. The app uses those fonts for live previews and renders each clock as a bitmap before sending it to the launcher. This keeps the artwork visible on launchers that ignore custom widget fonts. Animated GIFs use their first frame.

The [Rust library](src/lib.rs) handles theme search, settings, time formatting and the next minute boundary. The [Android layer](app/src/main/java/dev/paralyzed/moe) uses Java and JNI for the interface, widget placement and scheduling.

All widgets share one alarm. It does not wake a sleeping phone. Battery restrictions can delay updates. On Android 12 and 12L, check **Alarms & reminders** access for Moe Clock if the widget falls behind.

## Build from source

The tested toolchain uses JDK 21, Android SDK Platform 36, Build Tools 35.0.0, NDK r27d and stable Rust. Set `JAVA_HOME`, `ANDROID_HOME` and `ANDROID_NDK_HOME` to the corresponding directories. Windows builds also need the MSVC build tools for the Rust host executable.

```sh
git clone https://github.com/ghosvx/moe-clock.git
cd moe-clock
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android
cargo test --workspace --locked
./gradlew assembleDebug
```

On Windows, use `.\gradlew.bat assembleDebug`. The APK lands in `app/build/outputs/apk/debug/`. The first build needs network access for dependencies and the pinned theme archive. [The Gradle task](app/themes.gradle) verifies the archive’s SHA-256 checksum and extracts only the digits listed in the [catalog](src/catalog.tsv).

For a signed local build on Windows, run `.\release.ps1`. It creates a personal signing key in `.signing/` on the first run and protects its password with Windows DPAPI. Keep that directory private. A build signed with your own key cannot update the APK from GitHub Releases.

<details>
<summary>Run the Android rendering test</summary>

Use a test device or emulator with no release build installed.

```sh
./gradlew assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w dev.paralyzed.moe.test/dev.paralyzed.moe.CatalogTest
adb pull /sdcard/Android/data/dev.paralyzed.moe/files/themes.png
```

The test checks all 580 glyphs for visible pixels, measures each widget at three heights and exports a preview sheet.

</details>

## Artwork credits

Thank you to [journey-ad](https://github.com/journey-ad), the [Moe-Counter contributors](https://github.com/journey-ad/Moe-Counter/graphs/contributors) and the original artists who made the illustrated digits.

Moe Clock uses 58 sets from [Moe-Counter’s theme directory at commit `0d942bd`](https://github.com/journey-ad/Moe-Counter/tree/0d942bdd5b1903246a57e8e54a7088bf634f677b/assets/theme). See the [upstream credits](https://github.com/journey-ad/Moe-Counter/blob/0d942bdd5b1903246a57e8e54a7088bf634f677b/README.md#credits) for the sources named by the maintainers, including [A-SOUL](https://space.bilibili.com/703007996) and [moebooru](https://github.com/moebooru/moebooru).

Moe-Counter [explicitly excludes all themes from its MIT license](https://github.com/journey-ad/Moe-Counter/blob/0d942bdd5b1903246a57e8e54a7088bf634f677b/README.md#license). The artwork belongs to its respective rights holders. This repository does not grant permission to reuse the illustrations. For corrections to attribution or requests concerning a theme, please [open an issue](https://github.com/ghosvx/moe-clock/issues/new) with the theme name and a link to the original work.
