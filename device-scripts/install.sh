#!/system/bin/sh
# PUBG Copycat — one-shot installer (run from a root shell on the phone, or adb su)
# Usage: sh /sdcard/install.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "[Copycat] installing boot scripts..."
cp "$SCRIPT_DIR/98-copycat-stretch-watch.sh" /data/adb/service.d/ 2>/dev/null || {
  echo "[Copycat] ERROR: cannot write to /data/adb/service.d - is Magisk installed?"; exit 1;
}
cp "$SCRIPT_DIR/99-copycat-perf.sh" /data/adb/service.d/ 2>/dev/null || true
chmod 755 /data/adb/service.d/98-copycat-stretch-watch.sh
chmod 755 /data/adb/service.d/99-copycat-perf.sh 2>/dev/null || true

echo "[Copycat] installing watch config (kept if it already exists)..."
if [ ! -f /data/local/tmp/copycat_watch.conf ]; then
  cp "$SCRIPT_DIR/copycat_watch.conf.example" /data/local/tmp/copycat_watch.conf
else
  echo "[Copycat] existing config kept: /data/local/tmp/copycat_watch.conf"
fi

echo "[Copycat] installing hook config (kept if it already exists)..."
if [ ! -f /data/local/tmp/copycat.conf ]; then
  printf 'enabled=1\nverbose=1\n' > /data/local/tmp/copycat.conf
fi

echo "[Copycat] done. Reboot to start the watcher."
echo "[Copycat] logs: /data/local/tmp/copycat_watch.log and LSPosed log (tag [Copycat])"
