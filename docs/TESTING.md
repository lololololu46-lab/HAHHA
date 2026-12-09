# Testing guide

These are manual device tests. Build/CI checks only prove the code compiles and
unit tests pass - they do NOT prove anything works on the phone.

Run the tests in this order. Do not skip test 1.

## Preparation

```sh
su
wm size; wm density
pm path com.netease.newspike
```

Record the `wm size` / `wm density` output. This is your fallback baseline.

## 1. Baseline / already-customized display (required first)

1. Set a custom resolution yourself: `wm size 1080x2340`.
2. Install the module, create the config with `enabled=1`, reboot.
3. Check `/data/local/tmp/bloodstrike_original_display`: it must record
   `ORIG_SIZE=1080x2340` and `HAD_SIZE=1`.
4. Close Blood Strike without opening it. The display must come back to
   `1080x2340`, NOT to the factory default. This is the no-blind-reset test.

## 2. Game opens normally

Open Blood Strike. Within a few seconds `wm size` / `wm density` must show the
configured profile, and `/data/local/tmp/bloodstrike_watch.log` must contain
`profile applied and verified`.

## 3. Game closes normally

Return to the launcher. Within a few seconds the display must match the record
from test 1 (or be reset if no override existed), and the log must contain
`original display restored`.

## 4. Phone reboots

Reboot with a profile applied. After boot the watcher must restore the recorded
originals and its log must show `watcher started` plus
`original record already exists, not overwriting` - it must NOT overwrite the
saved record.

## 5. Watcher stops unexpectedly

Kill the watcher shell (or switch automatic detection off in the app while a
profile is applied). The display may stay stretched; that is expected - then
verify recovery: reboot, or remove the module; `uninstall.sh` must restore the
recorded values.

## 6. Module is disabled

Disable (not remove) the module in KernelSU, reboot with a stretched display.
The old override may persist. Restore manually with the recorded `ORIG_SIZE`
from `/data/local/tmp/bloodstrike_original_display`, then re-enable the module.

## 7. Module is uninstalled

Remove the module in KernelSU manager. The display must be restored from the
record, and `/data/local/tmp/bloodstrike_watch.*` plus the record file must be
gone.

## 8. Profile cannot be applied

Put an invalid line in the config, e.g. `com.netease.newspike=999999x1x300`
(note: 999999 must still match the WxHxD format; to trigger a real failure use
a value the device rejects, e.g. `com.netease.newspike=1x1x1` on a device that
refuses it). The watcher must log `profile apply FAILED ... restoring` and
leave the display at the recorded originals. It must never log success.

## App-side checks

- App opens, shows device info, root status and KernelSU detection.
- Edit/Apply with an invalid resolution or density shows a validation error
  and saves nothing.
- Apply with no root shows a clear failure, never success.
- Restore original display returns to the pre-profile values and the app keeps
  a recovery record until restoration is verified.
