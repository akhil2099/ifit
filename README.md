# i fit

<p align="center"><a href="docs/promo.mp4"><img src="docs/promo.gif" width="300" alt="i fit promo video preview"></a></p>
<p align="center"><a href="docs/promo.mp4"><b>▶ Watch the full video (75 s, with sound)</b></a></p>

Personal nutrition and weight-management app for Android. Offline, private, no account.

**Features:** calorie and macro targets (Mifflin-St Jeor with a gentle, floored deficit), 328-dish food database (North Indian, South Indian, Continental and more) with photos and "treat / smart pick" tags, food logging with units, meal planner with shopping list and swaps, weekly weight tracking with milestones, water, habits, budget, reminders, Dark / White / Warm themes, update notifications.

Promo video: [docs/promo.mp4](docs/promo.mp4) · Privacy: [PRIVACY.md](PRIVACY.md)

## Install
Download `i-fit-<version>.apk` from [Releases](../../releases), allow "install unknown apps", and open it. Verify the download against the `.sha256` file if you like. After that, the app tells you when a new version is out (Profile > App > Updates) and opens the download; installing it over the old one keeps all your data.

## Build
JDK 17, Android SDK 35, Gradle 8.7.

```
gradle assembleRelease    # signed APK if signing is configured, else unsigned
gradle bundleRelease      # AAB
```

Signing: create a keystore and a `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) outside the repo, at `~/.ifit-signing/keystore.properties` or point `IFIT_KEYSTORE_PROPS` at it. Keystores and properties files are git-ignored. Keep a backup of your keystore: updates must be signed with the same key.

App code is a single HTML/JS file (`app/src/main/assets/index.html`) in a WebView, with a small Java layer for notifications and theming.

Food photos are from Wikimedia Commons under open licences (credits in the app).
