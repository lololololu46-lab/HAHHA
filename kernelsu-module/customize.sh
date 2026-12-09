#!/system/bin/sh
# Blood Strike Display Profiles - KernelSU installer hooks.
# KernelSU runs customize.sh during module installation.

ui_print "- Blood Strike Display Profiles v3.0"
ui_print "- Target game: com.netease.newspike (Blood Strike Global) ONLY"
ui_print "- Watcher starts automatically after the next reboot"
ui_print "- Profile must be enabled in /data/local/tmp/bloodstrike_watch.conf"
ui_print "- Logs: /data/local/tmp/bloodstrike_watch.log"
ui_print "- The display hook is NOT part of this module and stays disabled"

set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/scripts/game-watcher.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
