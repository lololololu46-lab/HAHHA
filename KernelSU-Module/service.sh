#!/system/bin/sh
# PUBG Copycat - KernelSU module service script.
# Started by KernelSU (and Magisk) after boot. Launches the watcher.

MODDIR="${0%/*}"

until [ "$(getprop sys.boot_completed)" = "1" ]; do
  sleep 2
done
sleep 5

sh "$MODDIR/scripts/98-copycat-stretch-watch.sh" &
