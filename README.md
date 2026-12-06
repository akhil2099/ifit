# i fit

<p align="center"><img src="docs/demo.gif" width="270" alt="i fit app demo"></p>

Full-quality video: [docs/demo.mp4](docs/demo.mp4)

Personal nutrition and weight-management Android app (WebView wrapper around a single-file HTML/JS app, `app/src/main/assets/index.html`). Offline, data stays on the device. Includes a 128-item Kerala and restaurant food database, calorie targets, meal planner, weight, water, habits and budget tracking.

Build: JDK 17, Android SDK 35, Gradle 8.7 → `gradle assembleRelease`. Release signing expects `../keralafit.jks` (not in the repo); create your own keystore or switch to a debug build.

Food photos are from Wikimedia Commons under open licences; credits are in the app under Profile → Photo credits.
