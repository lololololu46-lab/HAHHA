# Troubleshooting

## The watcher does nothing when I open Blood Strike

1. Run `su -c 'cat /data/local/tmp/bloodstrike_watch.log'`. Is the watcher
   running at all? Look for `watcher started` after the last boot.
2. Check the config: it must contain the EXACT line
   `com.netease.newspike=1080x2340x300` (no spaces, no other package) and
   `enabled=1`.
3. The log will say `game foreground but profile disabled/missing` or
   `no valid WxHxD spec` when the config is wrong.

## The profile applies but the game looks wrong

`wm size` only changes the logical resolution. It does not change the render
resolution the game engine picks, and it does not force 120 Hz. Adjust
WIDTHxHEIGHTxDENSITY in the config, or disable the profile (`enabled=0`) until
you have values that look right.

## Display is stuck at a wrong resolution

```sh
su
cat /data/local/tmp/bloodstrike_original_display
wm size <value of ORIG_SIZE>     # only if HAD_SIZE=1
wm density <value of ORIG_DENSITY>  # only if HAD_DENSITY=1
# if HAD_SIZE=0 (no override existed before):
wm size reset
wm density reset
```

Or open the app and press **Restore original display**.

## The app says root is not available

KernelSU must grant `su` to the app. Open KernelSU manager and allow it. The
app never claims root from a permission declaration.

## The LSPosed hook does not stretch anything

That is expected: the hook is disabled by default and its method signature is
unverified on Android 17. Enable it only after reading `LIMITATIONS.md`, and
check LSPosed logs for the `BloodStrikeProfiles` tag.

## The module will not install in KernelSU

Make sure you downloaded `bloodstrike-profiles-kernelsu-module.zip` (built by
CI from the `kernelsu-module/` folder) and that the ZIP contains `module.prop`
at its top level.

## Logs to collect when reporting a problem

```sh
su
cat /data/local/tmp/bloodstrike_watch.log
cat /data/local/tmp/bloodstrike_original_display
wm size; wm density
getprop ro.build.version.release; getprop ro.build.version.sdk
```
