#!/system/bin/sh
# PUBG Copycat — performance + input-latency tuning
# Adapted from Carlo3271/Pubgm-Project- (MIT License), Copyright (c) Carlo3271.
# Written for Exynos 9810 (Galaxy S9); on a Galaxy S26 Ultra most sysfs paths
# differ, so every write is guarded and failures are silently skipped.
# Install as a Magisk boot script: /data/adb/service.d/99-copycat-perf.sh

until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
sleep 5

# CPU: raise the minimum frequency of every online core (value tuned for
# Exynos 9810; your S26 Ultra will cap it to whatever it supports).
for cpu in /sys/devices/system/cpu/cpu[0-9]*; do
  echo 1950000 > "$cpu/cpufreq/scaling_min_freq" 2>/dev/null
done

# Devfreq (memory interface & internal bus): Exynos paths; skipped elsewhere.
echo 1794000 > /sys/class/devfreq/17000010.devfreq_mif/scaling_devfreq_min 2>/dev/null
echo 534000 > /sys/class/devfreq/17000020.devfreq_int/scaling_devfreq_min 2>/dev/null

# System settings: kill animations.
settings put global window_animation_scale 0
settings put global transition_animation_scale 0
settings put global animator_duration_scale 0

# SurfaceFlinger low-latency props (runtime best-effort).
setprop debug.sf.latch_unsignaled 1
setprop debug.sf.disable_backpressure 1

# Persistent variants via resetprop (take full effect after reboot).
if command -v resetprop >/dev/null 2>&1; then
  resetprop -n debug.sf.latch_unsignaled 1
  resetprop -n debug.sf.disable_backpressure 1
  resetprop -n debug.sf.early_phase_offset_ns 0
  resetprop -n debug.sf.early_app_phase_offset_ns 0
  resetprop -n debug.sf.early_gl_phase_offset_ns 0
  resetprop -n debug.sf.early_gl_app_phase_offset_ns 0
  resetprop -n debug.sf.high_fps_early_phase_offset_ns 0
  resetprop -n debug.sf.high_fps_early_gl_phase_offset_ns 0
  resetprop -n debug.sf.high_fps_late_app_phase_offset_ns 0
  resetprop -n debug.sf.phase_offset_threshold_for_next_vsync_ns 0
fi
