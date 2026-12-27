<div align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png">

## About

Tomato is a minimalist Pomodoro timer for Android based on Material 3 Expressive.

</div>

<div align="center">

<a href="https://hosted.weblate.org/engage/tomato/?utm_source=widget">
  <img src="https://img.shields.io/weblate/progress/tomato?logo=weblate&labelColor=1a1a1a&color=2ecba9">
</a>
<a href="https://github.com/nsh07/tomato/releases/latest">
  <img src="https://img.shields.io/github/v/release/nsh07/tomato?logo=github&labelColor=1a1a1a">
</a>
<a href="https://f-droid.org/packages/org.nsh07.pomodoro">
  <img src="https://img.shields.io/f-droid/v/org.nsh07.pomodoro?logo=f-droid&labelColor=1a1a1a">
</a>
<a href="https://github.com/nsh07/tomato/blob/main/LICENSE">
  <img src="https://img.shields.io/github/license/nsh07/tomato?logo=gnu&color=blue&labelColor=1a1a1a">
</a>
<a href="https://discord.gg/MHhBQcxHu6">
  <img src=https://img.shields.io/discord/1455603400254292196?logo=discord&label=Discord&labelColor=1a1a1a&color=5865F2>
</a>

<p>
  <a href="https://play.google.com/store/apps/details?id=org.nsh07.pomodoro">
    <img src=".github/repo_photos/googleplay.png" width="200">
  </a>
  <a href="https://f-droid.org/packages/org.nsh07.pomodoro">
      <img src="https://f-droid.org/badge/get-it-on.png" width="200">
  </a>
  <a href="https://apt.izzysoft.de/fdroid/index/apk/org.nsh07.pomodoro">
    <img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" width="200">
  </a>
</p>
<p>
  <a href="https://hosted.weblate.org/engage/tomato/">
    <img src="https://hosted.weblate.org/widget/tomato/287x66-black.png" alt="Translation status" />
  </a>
</p>

<br/>

> *"It just might be the best looking timer app that I've ever seen"*

\- [*HowToMen* on YouTube](https://www.youtube.com/watch?v=iwvHk4SUrMQ&t=280s)

<br/>

> *"... an app to support this habit helps me stay focused and get things done. Currently, that app
is Tomato."*

\- [*Android
Authority*](https://www.androidauthority.com/best-new-android-apps-october-2025-3602966/)

<br/>

</div>

## Screenshots

<p align="center" width="100%">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="25%">
</p>

### Features

- Minimalist UI based on the latest Material 3 Expressive guidelines
- Detailed statistics of work/study times in an easy to understand manner
    - Stats for the current day visible at a glance
    - Stats for the last week and last month shown in an easy to read, clean graph
    - Additional stats for last week and month showing at what time of the day you're the most
      productive
- Customizable timer parameters
- Support for Now Bar/Live Updates on Android 16 and later
- Optional **Focus Guard** (Android-only): create custom **App Groups** (separate from Topics) to block distracting apps and/or selectively dismiss their notifications while a Focus timer is running

### Focus Guard (Android-only)

Focus Guard is an optional companion to Tomato's existing Topics and system Do Not Disturb (DND) controls:

- **Custom App Groups:** Manually group installed launchable apps (no auto-categorization); apps can belong to multiple groups, and uninstalled apps are handled gracefully.
- **Session-synced enforcement:** Active only while a Focus timer is running (deactivated automatically during pauses, breaks, completion, cancellation, and across Quick Settings Tile toggles and process recovery). Existing system DND state is preserved and restored when the timer ends.
- **Permissions & privacy:**
  - *Accessibility service* (`TYPE_WINDOW_STATE_CHANGED` only, `canRetrieveWindowContent="false"`): detects when an app from an active App Group enters the foreground and displays a Focus Guard screen with a **Return to Focus** action. Screen content is never read. Essential apps (Tomato, launcher, SystemUI, dialer, emergency screens, and Settings) are never blocked.
  - *Notification access*: inspects only the sender package name and notification key to dismiss notifications from active App Groups. Notification text and contents are never read, stored, or transmitted.
  - *Package visibility*: uses `<queries>` intent filters (`ACTION_MAIN`/`CATEGORY_LAUNCHER`, `ACTION_MAIN`/`CATEGORY_HOME`, `Settings.ACTION_SETTINGS`) instead of broad `QUERY_ALL_PACKAGES`.
  - *Battery optimization*: opens Android's battery optimization settings list so users can optionally allow unrestricted background operation (does not request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`).
- **Limitations:** App blocking is designed as mindful friction and is not unbypassable. Android only allows third-party apps to dismiss notifications *after* they are posted, so a brief heads-up or sound may still occur—enable Topic DND alongside Focus Guard if you also want silent focus.

## Translation

This project is [available on Hosted Weblate](https://hosted.weblate.org/engage/tomato/) for
translation.

You can contribute to this project even if you are not a developer by helping in
translating this project into languages you know.

<a href="https://hosted.weblate.org/engage/tomato/">
<img src="https://hosted.weblate.org/widget/tomato/horizontal-auto.svg" alt="Translation status" />
</a>

## Download

- **Google Play Store** (recommended): Tomato is available on the Google Play Store.
  [You can download it through this link](https://play.google.com/store/apps/details?id=org.nsh07.pomodoro).
- **F-Droid** (recommended): Tomato is available on the official F-Droid repository. Simply open
  your preferred F-Droid app and search for Tomato. Updates on F-Droid are generally a week late. To
  get faster updates, you can install it through
  the [IzzyOnDroid repository](https://apt.izzysoft.de/fdroid/).
- **GitHub releases**: Alternatively, you can manually download and install APKs from
  the [Releases](https://github.com/nsh07/Tomato/releases/latest) section of this repo (This method
  is not recommended, use Google Play/F-Droid instead).

> [!TIP]
> To [verify](https://developer.android.com/studio/command-line/apksigner#usage-verify) the APK
> downloaded from GitHub, use the following signing certificate fingerprints:
> ```
>   SHA1: B1:4E:17:93:11:E8:DB:D5:35:EF:8D:E9:FB:8F:FF:08:F8:EC:65:08
> SHA256: 07:BE:F3:05:81:BA:EE:8F:45:EC:93:E4:7E:E6:8E:F2:08:74:E5:0E:F5:70:9C:78:B2:EE:67:AC:86:BE:4C:3D
> ```
> The SHA256 and MD5 hashes of the individual APK files are also available in the `checksum.txt`
> file for each release.

## Donate

You can support Tomato's development
through [my GitHub Sponsors page](https://github.com/sponsors/nsh07)
or [my BuyMeACoffee page](https://coff.ee/nsh07):

<a href="https://github.com/sponsors/nsh07">
  <img src=".github/repo_photos/sponsors.png" width="128px">
</a>
<a href="https://coff.ee/nsh07">
  <img src=".github/repo_photos/bmc_qr.png" width="128px">
</a>

### Members and Sponsors

- Shun Min Chang ([@jack24254029](https://github.com/jack24254029) on GitHub)
- Chinedu Oji (on BuyMeACoffee)
- Zach Alden (on BuyMeACoffee)

## Special Thanks

Many thanks to Dimu ([@pdimu](https://github.com/pdimu) on GitHub) for helping design multiple features starting with version 2.0.

This app was made possible by these awesome libraries:

### All platforms

- [FileKit](https://filekit.mintlify.app/introduction) - Cross-platform file operations for Kotlin
  Multiplatform
- [MaterialKolor](https://github.com/jordond/materialkolor) - Dynamic Material 3 color schemes
- [Room](https://developer.android.com/jetpack/androidx/releases/room) - SQLite Database
- [Vico](https://guide.vico.patrykandpatrick.com/) - Powerful and extensible multiplatform chart
  library

### Desktop

- [Java Audio Stack](https://github.com/bowbahdoe/java-audio-stack) - Repackaged and modularized
  com.googlecode.soundlibs libraries

### Fonts

- [Google Sans Flex](https://fonts.google.com/specimen/Google+Sans+Flex) by
  Google<br/><img src=".github/repo_photos/google-sans-flex.jpg" width="400">

## Star History

Please give this repo a star if you liked my work

[![Star History Chart](https://app.repohistory.com/api/svg?repo=nsh07/Tomato&type=Date&background=F9FAEF&color=4C662B)](https://app.repohistory.com/star-history)
