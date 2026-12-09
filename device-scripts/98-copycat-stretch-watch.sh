#!/system/bin/sh
# PUBG Copycat — per-game stretch resolution watcher
# Adapted from Carlo3271/Pubgm-Project- (MIT License), Copyright (c) Carlo3271.
# Improvements over upstream:
#   - Multi-game: config file maps package=WxHxD, one line per game.
#   - Switching directly between two stretched games no longer resets in between
#     (kills the one-frame "normal" flicker upstream had).
#   - Config is reloaded live; edits apply without reboot.
#   - Ring-buffer style log at /data/local/tmp/copycat_watch.log.
#
# Install as a Magisk boot script: /data/adb/service.d/98-copycat-stretch-watch.sh

CONFIG="/data/local/tmp/copycat_watch.conf"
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

# Returns the stretch spec (WxHxD) for the given package, or empty if unlisted.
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

reset_normal() {
  wm size reset
  wm density reset
}

until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
sleep 5

log "watcher started (config: $CONFIG)"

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
      reset_normal
      log "restore (last stretched: $state_pkg)"
      state_pkg=""
    fi
  fi

  sleep "$POLL_INTERVAL"
done
