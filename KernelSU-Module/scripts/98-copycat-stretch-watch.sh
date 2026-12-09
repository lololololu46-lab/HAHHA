#!/system/bin/sh
# PUBG Copycat - per-game stretch watcher with ORIGINAL-SETTING RESTORATION.
# Adapted from Carlo3271/Pubgm-Project- (MIT License).
#
# Changes in this version (review fixes):
#   - saves the current display size/density (and whether overrides existed)
#     at startup, and restores exactly those on game exit instead of blindly
#     resetting; the saved values also persist to disk for post-reboot recovery
#   - works on KernelSU and Magisk (/data/adb/service.d)
#
# Config: /data/local/tmp/copycat_watch.conf (package=WIDTHxHEIGHTxDENSITY)

CONFIG="/data/local/tmp/copycat_watch.conf"
ORIG_FILE="/data/local/tmp/copycat_original_display"
LOG="/data/local/tmp/copycat_watch.log"
LOG_MAX_BYTES=102400
POLL_INTERVAL=2

log() {
  if [ -f "$LOG" ] && [ "$(wc -c < "$LOG")" -gt "$LOG_MAX_BYTES" ]; then
    tail -c $((LOG_MAX_BYTES / 2)) "$LOG" > "$LOG.tmp" 2>/dev/null
    mv "$LOG.tmp" "$LOG"
  fi
  echo "$(date '+%m-%d %H:%M:%S') $1" >> "$LOG" 2>/dev/null
}

spec_for() {
  grep -E "^$1=[0-9]+x[0-9]+x[0-9]+$" "$CONFIG" 2>/dev/null | head -n 1 | cut -d= -f2
}

apply_stretch() {
  W="$(echo "$1" | cut -dx -f1)"
  H="$(echo "$1" | cut -dx -f2)"
  D="$(echo "$1" | cut -dx -f3)"
  wm size "${W}x${H}"
  wm density "${D}"
}

save_original() {
  SIZE_INFO="$(wm size 2>/dev/null)"
  DENS_INFO="$(wm density 2>/dev/null)"
  ORIG_SIZE="$(echo "$SIZE_INFO" | grep -m1 'Override size:' | sed 's/.*Override size: //')"
  ORIG_DENSITY="$(echo "$DENS_INFO" | grep -m1 'Override density:' | sed 's/.*Override density: //')"
  HAD_SIZE=0; [ -n "$ORIG_SIZE" ] && HAD_SIZE=1
  HAD_DENSITY=0; [ -n "$ORIG_DENSITY" ] && HAD_DENSITY=1
  {
    echo "size=$ORIG_SIZE"
    echo "density=$ORIG_DENSITY"
    echo "had_size=$HAD_SIZE"
    echo "had_density=$HAD_DENSITY"
  } > "$ORIG_FILE" 2>/dev/null
  log "saved originals: size='$ORIG_SIZE' (override=$HAD_SIZE) density='$ORIG_DENSITY' (override=$HAD_DENSITY)"
}

restore_original() {
  if [ -f "$ORIG_FILE" ]; then
    . "$ORIG_FILE" 2>/dev/null
  fi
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
}

until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
sleep 5

log "watcher started (config: $CONFIG)"
save_original

state_pkg=""
last_config_mtime=0

while true; do
  if [ -f "$CONFIG" ]; then
    mtime="$(stat -c %Y "$CONFIG" 2>/dev/null || echo 0)"
    if [ "$mtime" != "$last_config_mtime" ]; then
      last_config_mtime="$mtime"
      log "config reloaded"
    fi
  fi

  fg=""
  focus="$(dumpsys window 2>/dev/null | grep -m1 -E 'mCurrentFocus|mFocusedApp')"
  for pkg in $(grep -E '^[a-zA-Z0-9_.]+=' "$CONFIG" 2>/dev/null | cut -d= -f1); do
    if echo "$focus" | grep -q "$pkg"; then
      fg="$pkg"
      break
    fi
  done

  if [ -n "$fg" ]; then
    spec="$(spec_for "$fg")"
    if [ -n "$spec" ] && [ "$state_pkg" != "$fg" ]; then
      apply_stretch "$spec"
      log "stretch $fg -> $spec"
      state_pkg="$fg"
    fi
  else
    if [ -n "$state_pkg" ]; then
      restore_original
      log "restored original display (last stretched: $state_pkg)"
      state_pkg=""
    fi
  fi

  sleep "$POLL_INTERVAL"
done
