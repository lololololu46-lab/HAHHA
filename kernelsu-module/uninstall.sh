#!/system/bin/sh
# Blood Strike Display Profiles - cleanup on module removal.
#
# Restoration rules (review fix applied here too):
#   - the save file uses UPPERCASE keys (ORIG_SIZE / ORIG_DENSITY / HAD_SIZE /
#     HAD_DENSITY) and restore checks exactly those names
#   - restore the recorded override when one existed; otherwise reset to the
#     default state (never blindly "reset" over a pre-existing user override)
#   - remove the record only after restoration has been attempted

if [ -f /data/local/tmp/bloodstrike_original_display ]; then
  . /data/local/tmp/bloodstrike_original_display 2>/dev/null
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
  rm -f /data/local/tmp/bloodstrike_original_display
fi

rm -f /data/local/tmp/bloodstrike_watch.conf
rm -f /data/local/tmp/bloodstrike_watch.log
rm -f /data/local/tmp/bloodstrike_hook.conf

echo "Blood Strike Display Profiles removed. Note: if you enabled the LSPosed hook, disable this module in LSPosed manager separately."
