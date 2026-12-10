# Shefo Home OS

A lightweight fullscreen home-control wall display for Samsung Galaxy Tab 4 7.0 3G (SM-T231 / degas3g).

## Target device
- Android 4.4.2 (API 19)
- ARMv7 (`armeabi-v7a`)
- 800x1280 panel; landscape UI

## Build
GitHub Actions builds a debug APK on every push to `main`. Download it from the workflow run's **Artifacts** section.

## Current milestone
The first milestone is the installable tablet shell: fullscreen landscape UI, persistent server address setting, and lightweight LAN reachability check. Device controls will be wired only after the Shefo Core V2 API contract is confirmed; no guessed command endpoints are used.
