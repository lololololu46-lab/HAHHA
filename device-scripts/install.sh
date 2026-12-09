#!/system/bin/sh
# PUBG Copycat - one-shot installer (run from a root shell: su -c sh install.sh)
# Works with KernelSU and Magisk (both use /data/adb/service.d).

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "[Copycat] installing boot scripts..."
if [ ! -d /data/adb/service.d ]; then
  echo "[Copycat] ERROR: /data/adb/service.d missing - is KernelSU/Magisk installed?"; exit 1
fi
cp "$SCRIPT_DIR/98-copycat-stretch-watch.sh" /data/adb/service.d/
cp "$SCRIPT_DIR/99-monitor.sh" /data/adb/service.d/ 2>/dev/null || true
chmod 755 /data/adb/service.d/98-copycat-stretch-watch.sh
chmod 755 /data/adb/service.d/99-monitor.sh 2>/dev/null || true

echo "[Copycat] installing watch config (kept if it already exists)..."
if [ ! -f /data/local/tmp/copycat_watch.conf ]; then
  cp "$SCRIPT_DIR/copycat_watch.conf.example" /data/local/tmp/copycat_watch.conf
else
  echo "[Copycat] existing config kept: /data/local/tmp/copycat_watch.conf"
fi

echo "[Copycat] hook is FAIL-SAFE OFF by default."
echo "[Copycat] To enable the LSPosed hook, run:"
echo "[Copycat]   printf 'enabled=1\nverbose=1\n' > /data/local/tmp/copycat.conf"
echo "[Copycat] Do this ONLY after the Android 17 hook check (see README)."

echo "[Copycat] done. Reboot to start the watcher."
echo "[Copycat] logs: /data/local/tmp/copycat_watch.log and LSPosed log (tag [Copycat])"
