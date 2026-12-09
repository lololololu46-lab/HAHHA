# Installation guide

Target: Samsung Galaxy S26 Ultra (SM-S948B), Android 17, KernelSU, Zygisk Next + LSPosed.

## 1. Install the app

1. Download the APK from the GitHub Actions artifacts (`bloodstrike-profiles-apks`).
2. Install it like any APK (allow "install unknown apps" if asked).
3. Open **Blood Strike Profiles**. Nothing changes on its own.

## 2. Grant what the app needs

- **Usage access**: the app shows a button that opens the exact settings page.
  It is required only for automatic game detection in the app's watcher service.
- **Notifications**: requested when you switch automatic detection on (Android 13+).
- **Root**: the app calls `su`; KernelSU shows a permission prompt the first time.

## 3. Install the KernelSU module (optional, for boot-time watching)

1. Download `bloodstrike-profiles-kernelsu-module.zip` from the Actions artifacts.
2. Open KernelSU manager -> Modules -> Install from storage -> pick the ZIP.
3. Reboot. The module's watcher starts after boot completes.

The module does **nothing** until you create its config:

```sh
su
cat > /data/local/tmp/bloodstrike_watch.conf <<'CONF'
com.netease.newspike=1080x2340x300
enabled=1
CONF
```

These profile values are unverified starting points. Test and adjust.

## 4. Enable the LSPosed hook (experimental, OFF by default)

1. Open LSPosed manager, enable **Blood Strike Profiles**, scope: system (`android`).
2. Reboot.
3. The hook stays disabled until you create:

```sh
su
cat > /data/local/tmp/bloodstrike_hook.conf <<'CONF'
enabled=0
verbose=1
CONF
```

Only set `enabled=1` after reading `LIMITATIONS.md`. On Android 17 the hook is
unverified and must be treated as experimental.

## 5. Uninstalling

- App: use the in-app **Restore original display** first, then uninstall normally.
- KernelSU module: remove it in KernelSU manager. `uninstall.sh` restores the
  recorded display settings and removes its configs and logs.
- LSPosed hook: disable the module in LSPosed manager and reboot. Also delete
  `/data/local/tmp/bloodstrike_hook.conf`.
