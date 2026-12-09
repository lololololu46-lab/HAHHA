#!/system/bin/sh
# Blood Strike Display Profiles - game watcher.
#
# Supports Blood Strike Global ONLY (com.netease.newspike), detected by EXACT
# package-token equality - never by a loose text fragment.
#
# Restoration rules (review fixes applied):
#   - the save file uses UPPERCASE keys (ORIG_SIZE / ORIG_DENSITY / HAD_SIZE /
#     HAD_DENSITY); save, restore and uninstall all use the same names
#   - originals are saved ONCE: an existing record is never overwritten, so a
#     user customization made before installation is preserved
#   - restore the recorded override when one existed; otherwise reset to the
#     default state (no blind reset over a pre-existing override)
#   - the profile is applied only on the game-open transition, never repeatedly
#
# Config: /data/local/tmp/bloodstrike_watch.conf
#   # Blood Strike Global only
#   com.netease.newspike=1080x2340x300
#   enabled=1
# Without enabled=1 (or without the file) the watcher only logs, never changes
# the display.

GAME_PKG="com.netease.newspike"
CONFIG="/data/local/tmp/bloodstrike_watch.conf"
ORIG_FILE="/data/local/tmp/bloodstrike_original_display"
LOG="/data/local/tmp/bloodstrike_watch.log"
LOG_MAX_BYTES=102400
POLL_INTERVAL=2

log() {
  if [ -f "$LOG" ] && [ "$(wc -c < "$LOG")" -gt "$LOG_MAX_BYTES" ]; then
    tail -c $((LOG_MAX_BYTES / 2)) "$LOG" > "$LOG.tmp" 2>/dev/null
    mv "$LOG.tmp" "$LOG"
  fi
  echo "$(date '+%m-%d %H:%M:%S') $1" >> "$LOG" 2>/dev/null
}

config_enabled() {
  [ -f "$CONFIG" ] || return 1
  grep -E '^enabled=(1|true)$' "$CONFIG" >/dev/null 2>&1
}

# Returns the WxHxD spec for the exact target package only.
spec_for() {
  grep -E "^${GAME_PKG}=[0-9]+x[0-9]+x[0-9]+$" "$CONFIG" 2>/dev/null \
    | head -n 1 | cut -d= -f2
}

# EXACT package extraction: pulls the package token out of the focus line and
# compares it with '=' equality. No substring matching on arbitrary text.
focused_pkg() {
  local line
  line="$(dumpsys window 2>/dev/null | grep -m1 -E 'mCurrentFocus|mFocusedApp')"
  echo "$line" | sed -n 's/.*u0 \([A-Za-z0-9._]*\).*/\1/p'
}

apply_profile() {
  W="$(echo "$1" | cut -dx -f1)"
  H="$(echo "$1" | cut -dx -f2)"
  D="$(echo "$1" | cut -dx -f3)"
  wm size "${W}x${H}"
  wm density "${D}"
}

save_original() {
  # SAVE-ONCE: if a valid record already exists, keep it. It may hold the
  # user's own pre-install customization; overwriting it would lose that.
  if [ -f "$ORIG_FILE" ] && grep -q '^HAD_SIZE=' "$ORIG_FILE" 2>/dev/null; then
    log "original record already exists, not overwriting"
    return 0
  fi
  SIZE_INFO="$(wm size 2>/dev/null)"
  DENS_INFO="$(wm density 2>/dev/null)"
  ORIG_SIZE="$(echo "$SIZE_INFO" | grep -m1 'Override size:' | sed 's/.*Override size: //')"
  ORIG_DENSITY="$(echo "$DENS_INFO" | grep -m1 'Override density:' | sed 's/.*Override density: //')"
  HAD_SIZE=0; [ -n "$ORIG_SIZE" ] && HAD_SIZE=1
  HAD_DENSITY=0; [ -n "$ORIG_DENSITY" ] && HAD_DENSITY=1
  {
    echo "ORIG_SIZE=$ORIG_SIZE"
    echo "ORIG_DENSITY=$ORIG_DENSITY"
    echo "HAD_SIZE=$HAD_SIZE"
    echo "HAD_DENSITY=$HAD_DENSITY"
    echo "SAVED_AT=$(date '+%s')"
  } > "$ORIG_FILE" 2>/dev/null
  log "saved originals once: size='$ORIG_SIZE' (override=$HAD_SIZE) density='$ORIG_DENSITY' (override=$HAD_DENSITY)"
}

restore_original() {
  ORIG_SIZE=""
  ORIG_DENSITY=""
  HAD_SIZE=0
  HAD_DENSITY=0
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

log "watcher started (target: $GAME_PKG, config: $CONFIG)"
save_original

state=0
last_config_mtime=0
warned_missing_profile=0

while true; do
  if [ -f "$CONFIG" ]; then
    mtime="$(stat -c %Y "$CONFIG" 2>/dev/null || echo 0)"
    if [ "$mtime" != "$last_config_mtime" ]; then
      last_config_mtime="$mtime"
      warned_missing_profile=0
      log "config reloaded (enabled=$(config_enabled && echo 1 || echo 0))"
    fi
  fi

  fg="$(focused_pkg)"

  if [ "$fg" = "$GAME_PKG" ]; then
    if [ "$state" = "0" ]; then
      if ! config_enabled; then
        if [ "$warned_missing_profile" = "0" ]; then
          warned_missing_profile=1
          log "game foreground but profile disabled/missing in config, no change"
        fi
      else
        spec="$(spec_for "$GAME_PKG")"
        if [ -z "$spec" ]; then
          if [ "$warned_missing_profile" = "0" ]; then
            warned_missing_profile=1
            log "game foreground but no valid WxHxD spec for $GAME_PKG, no change"
          fi
        else
          apply_profile "$spec"
          # verify what actually took effect instead of assuming success
          now_size="$(wm size 2>/dev/null | grep -m1 'Override size:' | sed 's/.*Override size: //')"
          if [ -n "$now_size" ] && [ "$now_size" = "$(echo "$spec" | cut -dx -f1)x$(echo "$spec" | cut -dx -f2)" ]; then
            log "profile applied and verified: $GAME_PKG -> $spec"
          else
            log "profile apply FAILED (requested $spec, override now '$now_size') - restoring"
            restore_original
          fi
          state=1
        fi
      fi
    fi
  else
    if [ "$state" = "1" ]; then
      restore_original
      log "game closed/left, original display restored"
      state=0
    fi
  fi

  sleep "$POLL_INTERVAL"
done
