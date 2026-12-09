# PUBG Copycat

Full-panel display stretch for rooted Android devices. An LSPosed/Xposed module
adapted from [Carlo3271/Pubgm-Project-](https://github.com/Carlo3271/Pubgm-Project-)
(MIT License), with the same core idea but easier to control:

- the original module forced the full panel with everything hardcoded
- **Copycat reads its settings from a config file at runtime** - toggle it,
  silence its logs, or retarget games without rebuilding the APK

## How it works (two layers, same as upstream)

1. **Hook layer** (`MainHook.java`, runs inside `system_server` via LSPosed):
   hooks `DisplayDevice.setProjectionLocked` and rewrites the display rect to
   the full physical panel. This removes the black bars that a plain
   `wm size` stretch leaves behind - the image is stretched across the whole
   screen, the "CRU equivalent" on Android.

2. **Watcher layer** (`98-copycat-stretch-watch.sh`, Magisk boot script):
   polls the foreground app every 2 s and applies `wm size`/`wm density` for
   games listed in the config, restoring normal resolution when they close.

The hook alone does nothing visible - the pair together gives per-game
stretched resolution with no black bars.

## Requirements

- Root with Magisk (for boot scripts and `wm` commands)
- LSPosed (Zygisk) installed and active
- Android 10+ (module minSdk 29; the projection hook was verified upstream on
  Android 14 and adapted for the Android 16 signature)

## Install

1. Build or download the APK (CI uploads `pubg-copycat-apks` artifacts).
2. Install the APK, then enable the module in LSPosed.
   Recommended scope: **Android System (android)** - required for the hook.
   Add your game's package to the scope too if you want the action-bar crash
   guard inside that app.
3. Reboot.

### Device-side setup (root shell or `adb su`)

```sh
# copy device-scripts/ and config/ to the phone first, e.g. via adb push
sh /sdcard/install.sh
```

`install.sh` copies the watcher and perf scripts to `/data/adb/service.d/`
(they start on boot) and installs the configs. Then reboot.

## Configuration

### Hook config: `/data/local/tmp/copycat.conf`

```ini
enabled=1    # 0 = hook does nothing (display back to stock projection)
verbose=1    # 0 = silent except setup/errors
```

Applied live, no reboot. This is the emergency kill switch: if something
looks wrong, set `enabled=0` and the display returns to stock behavior
immediately (games may need a restart to re-query the display).

### Watcher config: `/data/local/tmp/copycat_watch.conf`

```ini
# one game per line: package=WIDTHxHEIGHTxDENSITY
com.tencent.ig=1080x1440x432
```

Pick the resolution the *game* should render at; the hook then stretches it
over the full panel. Edits apply live. Find package names with:

```sh
adb shell pm list packages | grep -i strike
```

### Logs

- Watcher: `/data/local/tmp/copycat_watch.log`
- Hook: LSPosed manager -> Logs, entries tagged `[Copycat]`

## Improvements over upstream

| Area | Upstream | Copycat |
| --- | --- | --- |
| Hook toggle / logging | rebuild the APK | `/data/local/tmp/copycat.conf`, live reload |
| Game list | one hardcoded package | config file, many games, live reload |
| Switching between two stretched games | reset then re-apply (visible flicker) | direct switch, no reset in between |
| Watcher log | none | capped log file with timestamps |
| Hook hot path | sets rect every call | skips when the rect already matches |
| CI | none | GitHub Actions build + APK artifacts |
| Install | manual | `install.sh` boot-script installer |

## Troubleshooting

- **No stretch at all**: check LSPosed log for `[Copycat] setProjectionLocked
  hooks installed: N`. If N is 0 or the class isn't found, your Android
  version moved the method - send me the log and we'll adapt the signature
  handling.
- **System UI crashes after enabling**: set `enabled=0` in
  `/data/local/tmp/copycat.conf`, reboot, then report the LSPosed log.
- **Wrong colors/perf**: the perf script was written for a Galaxy S9; skip
  `99-copycat-perf.sh` on other devices until tuned.
- **Game still letterboxes**: the game renders at the `wm size` resolution;
  confirm the watcher applied it (`dumpsys window | grep -i size`) before
  blaming the hook.

## License

MIT - see [LICENSE](LICENSE). Contains code adapted from
Carlo3271/Pubgm-Project- (MIT).
