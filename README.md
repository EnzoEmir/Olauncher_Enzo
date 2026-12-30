# Olauncher_Enzo

**English** | [Português (Brasil)](README.pt-BR.md)

Olauncher_Enzo is a minimalist Android launcher that helps you use your phone less. The home screen is just text: no icons, no ads and no internet access. It shows how long you spend in each app and lets you set a daily limit for the ones that take too much of your time.

> **Unofficial, modified version of [Olauncher](https://github.com/tanujnotes/Olauncher)** by [tanujnotes](https://github.com/tanujnotes). It is based on v6.11.5, with my changes since November 2026, and is not affiliated with the original author. For the official app, go to the original repository.

<img src="docs/screenshots/home.jpg" alt="Home screen with the time spent in each app and the screen time in red, past the 3-hour goal" width="280">

## What I added

- **Daily app limits.** Choose from 15 minutes to 2 hours a day for each app.
- **Warnings before time runs out.** A notification when 10 minutes are left and another when the time is up.
- **A pause instead of a wall.** When the time is up, opening the app from the launcher shows a limit screen. Go back, or wait 10 seconds to get 5 more minutes.
- **Usage next to each app.** Today's time appears beside the app names, on the home screen and in the app list.
- **Daily screen time goal.** Set a goal from 1 to 6 hours. The screen time on the home screen turns red when you reach it.
- **Plain wallpaper.** Black or white to match the theme, made on the phone.

## What I removed

- The internet permission, even if a library asks for it.
- The daily wallpaper download, the promotional links and the device administrator screen lock.
- Cloud backup and device-to-device transfer of the app's data.

## Install

There is no ready-made download yet, so you need to [build the app](#development). It runs on Android 7.0 or later. Screen time, app limits and the daily goal need Android 10 or later.

After installing, open the app and choose **Set as default launcher** in its settings.

## How to use

- **Open the app list:** swipe up on the home screen.
- **Open the settings:** press and hold an empty part of the home screen.

### Limit an app

In the settings, tap the value next to **App limits**. The first time, Android asks you to allow usage access. Then choose **+ Add app**, pick the app and choose its daily time. Tap a limit to change it, or press and hold to remove it.

### Set a daily goal

In the settings, tap the value next to **Daily goal** and choose the number of hours. The goal is only a reminder and never blocks anything.

## How app limits work

No service keeps running in the background. When you open an app that has a limit, the launcher reads Android's usage log and decides whether to open it, warn you or show the limit screen. If the app opens, one alarm is set for the next warning. When it goes off, the launcher reads the real usage again before notifying you.

**Known limitation:** the limit screen only appears for apps opened from the launcher. Apps opened from a notification or from the recent apps screen do not go through it.

## Privacy

The app has no internet permission, so it cannot send your data anywhere. Your usage history is read on the phone and never leaves it. The original project link in the settings opens in your browser.

## Development

You need JDK 17 and Android SDK 36.

```bash
git clone https://github.com/EnzoEmir/Olauncher_Enzo.git
cd Olauncher_Enzo
chmod +x gradlew              # Linux and macOS only
./gradlew assembleDebug       # builds the debug APK
./gradlew testDebugUnitTest   # runs the tests
```

The app is written in Kotlin with Android Views, View Binding, ViewModel, LiveData, Navigation and Coroutines.

- [`AppLimits.kt`](app/src/main/java/app/olauncher/data/AppLimits.kt) has the limit rules, kept apart from the Android APIs and covered by [unit tests](app/src/test/java/app/olauncher/data/AppLimitsTest.kt).
- [`AppLimitAlarms.kt`](app/src/main/java/app/olauncher/helper/AppLimitAlarms.kt) has the alarms and notifications.
- [`build-apk.yml`](.github/workflows/build-apk.yml) builds and signs the APK with GitHub Actions on every push to `main`. The signing key is stored in the repository secrets, never in the code.

## License and credits

Olauncher_Enzo is available under the [GNU GPLv3](LICENSE), the same license as the original project.

- **Original project:** [Olauncher](https://github.com/tanujnotes/Olauncher), by [tanujnotes](https://github.com/tanujnotes) and contributors.
- **Changes in this version:** [EnzoEmir](https://github.com/EnzoEmir).
