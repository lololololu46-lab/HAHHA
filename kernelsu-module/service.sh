#!/system/bin/sh
# Blood Strike Display Profiles - KernelSU module service script.
# Started by KernelSU after boot. Launches the game watcher in the background.

MODDIR="${0%/*}"

until [ "$(getprop sys.boot_completed)" = "1" ]; do
  sleep 2
done
sleep 5

sh "$MODDIR/scripts/game-watcher.sh" &
