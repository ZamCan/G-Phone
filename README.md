# G Phone
Native Android dialer and SIM-aware network services.

## Build
Java 17, Gradle 8.9, Android SDK 35. The single active build is `app/build.gradle.kts`. Application ID: `tz.zamcan.gphone` (preserves the previous effective Gradle package). Version 1.7 / code 8.

`gradle --no-daemon assembleDebug bundleRelease`

[Android test build and downloadable artifacts](https://github.com/ZamCan/G-Phone/actions). Debug APK is for testing; unsigned AAB is not a signed store release.

## Launch status
Source implementation does not establish device functionality. See [launch acceptance](docs/LAUNCH-ACCEPTANCE.md). Do not publish before the required checks pass. Carrier codes may vary; do not treat the catalog as live verified worldwide.
