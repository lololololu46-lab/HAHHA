package com.bloodstrike.profiles;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.view.Display;

import java.util.Formatter;
import java.util.Locale;

/**
 * Device and display identification.
 *
 * Reads system properties, wm size/density through the root shell, and the
 * physical display modes through Android's own DisplayManager API. It never
 * assumes a refresh rate: everything shown comes from the device.
 *
 * If the device is not the target (SM-S948B / m3q), {@link #recognized} is
 * false and the rest of the app enters safe mode (no automatic profiles).
 */
public class DeviceInfo {

    public final String model;
    public final String device;
    public final String hardware;
    public final String androidRelease;
    public final int sdk;
    public final String logicalSize;
    public final String logicalDensity;
    public final String supportedModes;
    public final int activeModeId;
    public final float activeRefreshRate;
    public final boolean kernelSuDetected;
    public final boolean recognized;
    public final String warning;

    private DeviceInfo(String model, String device, String hardware, String androidRelease,
                       int sdk, String logicalSize, String logicalDensity,
                       String supportedModes, int activeModeId, float activeRefreshRate,
                       boolean kernelSuDetected, boolean recognized, String warning) {
        this.model = model;
        this.device = device;
        this.hardware = hardware;
        this.androidRelease = androidRelease;
        this.sdk = sdk;
        this.logicalSize = logicalSize;
        this.logicalDensity = logicalDensity;
        this.supportedModes = supportedModes;
        this.activeModeId = activeModeId;
        this.activeRefreshRate = activeRefreshRate;
        this.kernelSuDetected = kernelSuDetected;
        this.recognized = recognized;
        this.warning = warning;
    }

    public static DeviceInfo collect(Context context) {
        String model = Build.MODEL == null ? "?" : Build.MODEL;
        String device = Build.DEVICE == null ? "?" : Build.DEVICE;
        String hardware = Build.HARDWARE == null ? "?" : Build.HARDWARE;
        String release = Build.VERSION.RELEASE == null ? "?" : Build.VERSION.RELEASE;
        int sdk = Build.VERSION.SDK_INT;

        RootManager root = RootManager.get();
        RootManager.Result size = root.exec("wm size");
        RootManager.Result dens = root.exec("wm density");
        String logicalSize = firstOf(size.output, "Override size: ", "Physical size: ");
        String logicalDensity = firstOf(dens.output, "Override density: ", "Physical density: ");
        if (logicalSize == null) {
            Engine.logErrorSafe("wm size unreadable: " + size.error);
        }
        if (logicalDensity == null) {
            Engine.logErrorSafe("wm density unreadable: " + dens.error);
        }

        String modes = "";
        int activeId = -1;
        float refresh = 0f;
        String warning = null;
        try {
            DisplayManager dm = (DisplayManager) context
                    .getSystemService(Context.DISPLAY_SERVICE);
            Display display = dm == null ? null : dm.getDisplay(Display.DEFAULT_DISPLAY);
            if (display != null) {
                Display.Mode active = display.getMode();
                activeId = active.getModeId();
                refresh = active.getRefreshRate();
                StringBuilder sb = new StringBuilder();
                Formatter fmt = new Formatter(sb, Locale.US);
                for (Display.Mode mode : display.getSupportedModes()) {
                    if (sb.length() > 0) {
                        sb.append(", ");
                    }
                    fmt.format("%dx%d@%.0f (id %d)", mode.getPhysicalWidth(),
                            mode.getPhysicalHeight(), mode.getRefreshRate(), mode.getModeId());
                }
                modes = sb.toString();
            } else {
                warning = "display not readable";
            }
        } catch (Throwable t) {
            warning = "display modes unavailable: " + t;
        }

        RootManager.Result ksu = root.exec("command -v ksud");
        boolean kernelSu = ksu.success && !ksu.output.trim().isEmpty();
        Engine.logSafe("root manager: " + (kernelSu ? "KernelSU (ksud found)" : "su (manager not identified)"));

        boolean recognized = "SM-S948B".equals(model) || "m3q".equals(device);
        if (!recognized && warning == null) {
            warning = "unrecognized device, safe mode active";
        }

        Engine.logSafe("device: " + model + " (" + device + ", " + hardware + ")");
        Engine.logSafe("android: " + release + " (SDK " + sdk + ")");
        if (logicalSize != null) {
            Engine.logSafe("current resolution: " + logicalSize);
        }
        if (logicalDensity != null) {
            Engine.logSafe("current density: " + logicalDensity);
        }
        if (activeId >= 0) {
            Engine.logSafe("active mode id " + activeId + " @ "
                    + Math.round(refresh) + "Hz");
        }

        return new DeviceInfo(model, device, hardware, release, sdk,
                logicalSize, logicalDensity, modes, activeId, refresh,
                kernelSu, recognized, warning);
    }

    private static String firstOf(String source, String prefix1, String prefix2) {
        String a = extract(source, prefix1);
        if (a != null) {
            return a;
        }
        return extract(source, prefix2);
    }

    private static String extract(String source, String prefix) {
        if (source == null) {
            return null;
        }
        for (String line : source.split("\n")) {
            int idx = line.indexOf(prefix);
            if (idx >= 0) {
                return line.substring(idx + prefix.length()).trim();
            }
        }
        return null;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append(model).append(" (").append(device).append(", ").append(hardware).append(")\n");
        sb.append("Android ").append(androidRelease).append(" (SDK ").append(sdk).append(")\n");
        sb.append("Root manager: ").append(kernelSuDetected ? "KernelSU" : "su (generic)").append("\n");
        sb.append("Logical resolution: ").append(logicalSize == null ? "?" : logicalSize).append("\n");
        sb.append("Density: ").append(logicalDensity == null ? "?" : logicalDensity).append(" DPI\n");
        if (activeModeId >= 0) {
            sb.append("Active mode: id ").append(activeModeId).append(" @ ")
                    .append(Math.round(activeRefreshRate)).append("Hz\n");
        } else {
            sb.append("Active mode: unknown\n");
        }
        sb.append("Supported modes: ").append(supportedModes.isEmpty() ? "?" : supportedModes);
        return sb.toString();
    }
}
