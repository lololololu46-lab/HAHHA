#!/system/bin/sh
# PUBG Copycat - read-only monitoring/diagnostics.
# The old 99-copycat-perf.sh (CPU/GPU frequency forcing, SurfaceFlinger
# tuning from the S9 hardware) was REMOVED per project safety rules.
# This script changes nothing - it only prints information.

echo "== device =="
getprop ro.product.model
getprop ro.product.device
getprop ro.hardware
getprop ro.build.version.release
getprop ro.build.version.sdk

echo "== display =="
wm size
wm density
dumpsys display 2>/dev/null | grep -E 'mActiveModeId|supportedModes' | head -20

echo "== battery / thermal (read-only) =="
dumpsys battery 2>/dev/null | grep -E 'level|temperature' | head -5

echo "== packages =="
pm path com.tencent.ig 2>/dev/null || echo "PUBG not installed"
pm path com.netease.newspike 2>/dev/null || echo "Blood Strike not installed"

echo "note: wm size changes the logical display only; it does not force 120Hz"
