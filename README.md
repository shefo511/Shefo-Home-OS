# Shefo Home OS

A lightweight fullscreen home-control wall display for Samsung Galaxy Tab 4 7.0 3G (SM-T231 / degas3g).

## Target device
- Android 4.4.2 (API 19)
- ARMv7 (`armeabi-v7a`)
- 800x1280 panel; landscape UI

## Build
GitHub Actions builds a debug APK on every push to `main`. Download it from the workflow run's **Artifacts** section.

## Current milestone
The tablet shell is connected to Shefo Core V2 on the local network. It checks the public `/api/health` endpoint, authenticates read-only requests using `X-API-Token`, and displays ESP8266 connectivity, device names/count, and timer count. The Core URL and Admin API token are configured locally in the app's Settings screen.

No device toggle or other state-changing commands are sent by this milestone.
