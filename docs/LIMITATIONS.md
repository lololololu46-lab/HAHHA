# Known limitations

## Tested vs untested (honest split)

Verified in this build environment:

- The Gradle project compiles (CI build).
- Unit tests pass (game detection, validation, profile flow).
- All shell scripts pass `sh -n` syntax checks.
- The KernelSU module ZIP has a valid structure.

NOT verified (needs the actual phone):

- Nothing has been tested on the Samsung Galaxy S26 Ultra / Android 17.
- The profile values (1080x2340 @ 300 DPI) are unverified starting points.
- The LSPosed hook is entirely untested on Android 17.

## Display behaviour

- `wm size` / `wm density` change Android's logical display only. They do not
  switch the panel's physical display mode and do not guarantee 120 Hz. The
  game's own render resolution may be unrelated to the logical override.
- The logical resolution override may not change how the game engine renders.
  The visible result can range from "stretched" to "no change" to "black
  bars/cropping" depending on the game.
- Samsung display modes, Game Booster and One UI may override or reset logical
  display changes at any time.

## The LSPosed hook

- Hooks `DisplayDevice.setProjectionLocked` in system_server. The signature
  used was verified for Android 14-16 only. On Android 17 Samsung firmware the
  method may not exist, may have different parameters, or may behave
  differently.
- Because of that, the hook is FAIL-SAFE DISABLED. It stays off until you
  create `/data/local/tmp/bloodstrike_hook.conf` with `enabled=1`.
- The hook stretches the whole display, not just the game. It has no per-game
  targeting.
- A broken hook can, in the worst case, disturb system display output up to a
  reboot. It cannot be verified safe from source inspection alone.

## Detection

- The KernelSU watcher detects the foreground app from `dumpsys window`
  focus lines with exact package-token equality. Some OEM focus reporting may
  lag or briefly report the launcher during transitions.
- The app's automatic detection needs Usage Access. If Android revokes it, the
  app's watcher stops switching (it logs and shows the missing permission).
- If the app process is force-stopped, only the KernelSU module (if installed)
  keeps watching. The app persists a recovery record and offers restore on
  next launch.

## Scope

- Blood Strike Global (`com.netease.newspike`) only. No other game.
- This is a display-profile tool. It does not modify the game, its memory, its
  files, anti-cheat components or network traffic, and it does not promise any
  FPS increase.
- No CPU/GPU/thermal tuning is performed anywhere in this project.
