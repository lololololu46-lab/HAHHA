# Blood Strike Profiles

A combined Android project for **Blood Strike Global** (`com.netease.newspike`) ONLY, built from two earlier projects (the S26 Gaming Profiles app and the Copycat LSPosed rework of [Carlo3271/Pubgm-Project-](https://github.com/Carlo3271/Pubgm-Project-), MIT License).

Target device: Samsung Galaxy S26 Ultra (SM-S948B), Android 17 (SDK 37), KernelSU, Zygisk Next + LSPosed.

## What is in here

| Part | Location | What it does |
| --- | --- | --- |
| Android app | `app/` | Launcher app + optional LSPosed module in one APK: device/root/KernelSU info, editable Blood Strike profile (disabled by default), manual Apply with verification and rollback, restore button, recovery record, diagnostics, logs, unit tests |
| KernelSU module | `kernelsu-module/` | Boot-time watcher: applies the configured profile when Blood Strike opens, restores the recorded original display when it closes, on reboot, and on module disable/uninstall |
| Configs | `config/` | Example watcher and hook configs |
| Docs | `docs/` | INSTALL, TESTING (8 required situations), TROUBLESHOOTING, LIMITATIONS |

## Safety design

- **Blood Strike Global only.** Exact package equality (`com.netease.newspike`) everywhere: no fragment matching, no other game.
- **Hook fail-safe OFF.** The LSPosed `DisplayDevice.setProjectionLocked` hook is compiled in but stays disabled until you create `/data/local/tmp/bloodstrike_hook.conf` with `enabled=1`. Its signature is verified for Android 14-16 only and is **unverified on Android 17**.
- **No blind resets.** Original display settings are saved once to `/data/local/tmp/bloodstrike_original_display` (uppercase keys `ORIG_SIZE`/`ORIG_DENSITY`/`HAD_SIZE`/`HAD_DENSITY`) and never overwritten. Restore uses the recorded override when one existed; only a clean default state is reset.
- **Apply-then-verify.** Both the app and the watcher read the display back after applying and restore on mismatch. Failures are logged, never reported as success.
- **No performance tuning.** No CPU/GPU/thermal changes anywhere.

## Status (honest)

Build-verified: project compiles, unit tests pass, scripts pass `sh -n`, module ZIP structure is valid (see CI artifacts).

Device-UNTESTED: nothing here has been tested on the S26 Ultra / Android 17. Profile values are unverified examples. The hook is disabled by default for that reason. See `docs/LIMITATIONS.md`.

## Build / artifacts

CI (`.github/workflows/android.yml`) publishes:

- `bloodstrike-profiles-apks` — debug + release APKs
- `bloodstrike-profiles-kernelsu-module` — `bloodstrike-profiles-kernelsu-module.zip`
- `bloodstrike-profiles-source` — source ZIP

## License

Project changes: MIT (see `LICENSE`). The display-hook implementation is adapted from Carlo3271/Pubgm-Project- (MIT).
