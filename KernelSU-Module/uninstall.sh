#!/system/bin/sh
# PUBG Copycat - cleanup on module removal.
# Best effort: restore display and remove configs/logs. The display restore
# only runs if the watcher left an override behind.

if [ -f /data/local/tmp/copycat_original_display ]; then
  . /data/local/tmp/copycat_original_display 2>/dev/null
  if [ "$HAD_SIZE" = "1" ] && [ -n "$ORIG_SIZE" ]; then
    wm size "$ORIG_SIZE"
  else
    wm size reset
  fi
  if [ "$HAD_DENSITY" = "1" ] && [ -n "$ORIG_DENSITY" ]; then
    wm density "$ORIG_DENSITY"
  else
    wm density reset
  fi
  rm -f /data/local/tmp/copycat_original_display
fi

rm -f /data/local/tmp/copycat_watch.conf
rm -f /data/local/tmp/copycat_watch.log
rm -f /data/local/tmp/copycat.conf

echo "PUBG Copycat cleaned up. Note: the LSPosed hook must be disabled in LSPosed manager separately."
