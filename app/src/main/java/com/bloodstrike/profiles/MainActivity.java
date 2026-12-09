package com.bloodstrike.profiles;

import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen dashboard: home info, system controls, profile editors,
 * diagnostics and logs. Every visible control is functional. All root work
 * runs on a background executor.
 */
public class MainActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView safeWarning;
    private TextView deviceInfo;
    private TextView rootStatus;
    private TextView usageStatus;
    private TextView activeGameText;
    private TextView recoveryStatus;
    private TextView profileCard;
    private TextView diagOutput;
    private TextView logView;
    private Switch autoDetectSwitch;
    private Button grantUsageButton;
    private Button exportLogsButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Engine.init(this);
        setContentView(R.layout.activity_main);

        safeWarning = findViewById(R.id.safeWarning);
        deviceInfo = findViewById(R.id.deviceInfo);
        rootStatus = findViewById(R.id.rootStatus);
        usageStatus = findViewById(R.id.usageStatus);
        activeGameText = findViewById(R.id.activeGameText);
        recoveryStatus = findViewById(R.id.recoveryStatus);
        profileCard = findViewById(R.id.profileCard);
        diagOutput = findViewById(R.id.diagOutput);
        logView = findViewById(R.id.logView);
        autoDetectSwitch = findViewById(R.id.autoDetectSwitch);
        grantUsageButton = findViewById(R.id.grantUsageButton);
        exportLogsButton = (Button) findViewById(R.id.exportLogs);

        findViewById(R.id.profileEdit).setOnClickListener(v ->
                editProfile(GameConfig.BLOOD_STRIKE));
        findViewById(R.id.profileApply).setOnClickListener(v ->
                applyProfile(GameConfig.BLOOD_STRIKE));

        findViewById(R.id.restoreButton).setOnClickListener(v -> restoreDisplay());
        findViewById(R.id.diagRoot).setOnClickListener(v -> runDiag("root"));
        findViewById(R.id.diagDevice).setOnClickListener(v -> runDiag("device"));
        findViewById(R.id.diagDisplay).setOnClickListener(v -> runDiag("display"));
        findViewById(R.id.diagPackages).setOnClickListener(v -> runDiag("packages"));
        findViewById(R.id.clearLogs).setOnClickListener(v -> {
            Engine.log.clearMemory();
            logView.setText("");
        });
        exportLogsButton.setOnClickListener(v -> exportLogs());
        grantUsageButton.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Usage settings not found", Toast.LENGTH_SHORT).show();
            }
        });
        autoDetectSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                toggleWatcher(isChecked));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
        maybeOfferRecovery();
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    private boolean hasUsageAccess() {
        AppOpsManager ops = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        if (ops == null) {
            return false;
        }
        int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_PACKAGE_USAGE_STATS,
                Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void refresh() {
        boolean usageOk = hasUsageAccess();
        usageStatus.setText(usageOk
                ? "Usage access: granted"
                : "Usage access: missing (needed for auto-detection)");
        usageStatus.setTextColor(usageOk ? 0xFF4CAF50 : 0xFFFF5252);
        grantUsageButton.setVisibility(usageOk ? View.GONE : View.VISIBLE);
        autoDetectSwitch.setOnCheckedChangeListener(null);
        autoDetectSwitch.setChecked(Engine.settings.autoDetection());
        autoDetectSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                toggleWatcher(isChecked));
        String active = Engine.profiles.activePackage();
        activeGameText.setText(active.isEmpty()
                ? "Active game: none"
                : "Active game: " + GameDetector.identify(active));
        recoveryStatus.setText(RecoveryManager.hasRecord(this)
                ? "Recovery record: PRESENT\n" + RecoveryManager.read(this).describe()
                : "Recovery record: none");
        logView.setText(Engine.log.snapshot());

        deviceInfo.setText("collecting device info...");
        rootStatus.setText("checking root...");
        rootStatus.setTextColor(0xFFB0B0B0);

        Engine.collectDeviceAsync(this);

        executor.execute(() -> {
            final boolean root = RootManager.get().isRootAvailable();
            Engine.logSafe("root access: " + (root ? "granted" : "not available"));
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                rootStatus.setText(root
                        ? "Root (KernelSU/su): available"
                        : "Root: NOT available - display commands will fail");
                rootStatus.setTextColor(root ? 0xFF4CAF50 : 0xFFFF5252);
            });
        });

        executor.execute(() -> {
            final DeviceInfo info = DeviceInfo.collect(this);
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                deviceInfo.setText(info.summary());
                safeWarning.setVisibility(info.recognized ? View.GONE : View.VISIBLE);
                safeWarning.setText(info.warning == null ? "" : info.warning);
            });
        });

        executor.execute(() -> {
            final List<GameConfig.Profile> profiles = Engine.settings.loadProfiles();
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                GameConfig.Profile p = profiles.isEmpty()
                        ? GameConfig.bloodDefault() : profiles.get(0);
                profileCard.setText(p.label() + "\n" + p.packageName
                        + "\n" + p.resolution + " @ " + p.density + " DPI"
                        + "\nEnabled: " + (p.enabled ? "YES" : "NO")
                        + "\n(example settings only until tested on device)");
            });
        });
    }

    private void maybeOfferRecovery() {
        if (!RecoveryManager.hasRecord(this)) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Interrupted session")
                .setMessage("A recovery record exists. The display may still be "
                        + "modified from an earlier session.\n\nRestore the original "
                        + "display now?")
                .setPositiveButton("Restore", (dialog, which) -> restoreDisplay())
                .setNegativeButton("Later", null)
                .show();
    }

    private void toggleWatcher(boolean enable) {
        Engine.settings.setAutoDetection(enable);
        Intent intent = new Intent(this, GameMonitorService.class);
        if (enable) {
            if (!hasUsageAccess()) {
                Toast.makeText(this, "Grant Usage Access first", Toast.LENGTH_SHORT).show();
                autoDetectSwitch.setOnCheckedChangeListener(null);
                autoDetectSwitch.setChecked(false);
                autoDetectSwitch.setOnCheckedChangeListener((bv, c) -> toggleWatcher(c));
                Engine.settings.setAutoDetection(false);
                return;
            }
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            }
            startForegroundService(intent);
            Engine.logSafe("watcher started by user");
        } else {
            stopService(intent);
            Engine.logSafe("watcher stopped by user");
        }
    }

    private void editProfile(String packageName) {
        GameConfig.Profile def = GameConfig.defaultFor(packageName);
        if (def == null) {
            return;
        }
        if (!GameConfig.BLOOD_STRIKE.equals(packageName)) {
            Toast.makeText(this, "Only Blood Strike Global is supported",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        final GameConfig.Profile current = new GameConfig.Profile(def.name, def.packageName,
                Engine.settings.profileResolution(packageName, def.resolution),
                Engine.settings.profileDensity(packageName, def.density),
                Engine.settings.profileEnabled(packageName));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        final EditText resInput = new EditText(this);
        resInput.setHint("resolution WxH (e.g. 1080x2340)");
        resInput.setText(current.resolution);
        box.addView(resInput);

        final EditText denInput = new EditText(this);
        denInput.setHint("density (100-800)");
        denInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        denInput.setText(String.valueOf(current.density));
        box.addView(denInput);

        final CheckBox enabledCheck = new CheckBox(this);
        enabledCheck.setText("Enabled (allow automatic switching)");
        enabledCheck.setChecked(current.enabled);
        box.addView(enabledCheck);

        new AlertDialog.Builder(this)
                .setTitle(current.label())
                .setView(box)
                .setPositiveButton("Save", (dialog, which) -> {
                    String res = resInput.getText().toString().trim();
                    String resProblem = ValidationManager.validateResolution(res);
                    if (resProblem != null) {
                        Toast.makeText(this, "Not saved: " + resProblem,
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    int den;
                    try {
                        den = Integer.parseInt(denInput.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Not saved: bad density",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String denProblem = ValidationManager.validateDensity(den);
                    if (denProblem != null) {
                        Toast.makeText(this, "Not saved: " + denProblem,
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    Engine.settings.setProfileResolution(packageName, res);
                    Engine.settings.setProfileDensity(packageName, den);
                    Engine.settings.setProfileEnabled(packageName, enabledCheck.isChecked());
                    Engine.logSafe("profile saved: " + current.label()
                            + " " + res + " @ " + den
                            + (enabledCheck.isChecked() ? " (enabled)" : " (disabled)"));
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyProfile(String packageName) {
        List<GameConfig.Profile> profiles = Engine.settings.loadProfiles();
        GameConfig.Profile target = null;
        for (GameConfig.Profile p : profiles) {
            if (p.packageName.equals(packageName)) {
                target = p;
                break;
            }
        }
        if (target == null) {
            return;
        }
        final GameConfig.Profile profile = target;
        if (Engine.safeMode) {
            Toast.makeText(this, "Safe mode: unrecognized device, apply blocked",
                    Toast.LENGTH_LONG).show();
            return;
        }
        executor.execute(() -> {
            if (!RootManager.get().isRootAvailable()) {
                Engine.logErrorSafe("apply skipped: no root");
                runOnUiThread(() -> Toast.makeText(this,
                        "No root available", Toast.LENGTH_SHORT).show());
                return;
            }
            final boolean ok = Engine.display.applyProfile(profile);
            runOnUiThread(() -> {
                if (!isFinishing()) {
                    Toast.makeText(this, ok
                            ? profile.label() + " applied and verified"
                            : profile.label() + " FAILED - display restored",
                            Toast.LENGTH_LONG).show();
                    refresh();
                }
            });
        });
    }

    private void restoreDisplay() {
        executor.execute(() -> {
            if (!RootManager.get().isRootAvailable()) {
                Engine.logErrorSafe("restore skipped: no root");
                runOnUiThread(() -> Toast.makeText(this,
                        "No root available", Toast.LENGTH_SHORT).show());
                return;
            }
            final boolean ok = Engine.display.restore();
            runOnUiThread(() -> {
                if (!isFinishing()) {
                    Toast.makeText(this, ok ? "Display restored (verified)"
                            : "Restore failed - see logs", Toast.LENGTH_LONG).show();
                    refresh();
                }
            });
        });
    }

    private void runDiag(String kind) {
        diagOutput.setText("running " + kind + " test...");
        executor.execute(() -> {
            final StringBuilder sb = new StringBuilder();
            RootManager root = RootManager.get();
            if ("root".equals(kind)) {
                RootManager.Result id = root.exec("id");
                sb.append("$ id\n").append(id.output)
                        .append(id.success && id.output.contains("uid=0")
                                ? "ROOT OK (uid 0)" : "ROOT FAILED");
            } else if ("device".equals(kind)) {
                for (String prop : new String[]{"ro.product.model", "ro.product.device",
                        "ro.hardware", "ro.build.version.release", "ro.build.version.sdk"}) {
                    RootManager.Result r = root.exec("getprop " + prop);
                    sb.append("$ getprop ").append(prop).append("\n").append(r.output);
                    if (!r.success) {
                        sb.append("(failed: ").append(r.error).append(")\n");
                    }
                }
            } else if ("display".equals(kind)) {
                for (String cmd : new String[]{"wm size", "wm density",
                        "dumpsys display | grep -E 'mActiveModeId|supportedModes'"}) {
                    RootManager.Result r = root.exec(cmd);
                    sb.append("$ ").append(cmd).append("\n").append(r.output);
                    if (!r.success) {
                        sb.append("(failed: ").append(r.error).append(")\n");
                    }
                }
            } else if ("packages".equals(kind)) {
                RootManager.Result r = root.exec("pm path " + GameConfig.BLOOD_STRIKE);
                sb.append("$ pm path ").append(GameConfig.BLOOD_STRIKE).append("\n")
                        .append(r.output.isEmpty() ? "NOT INSTALLED\n" : r.output);
            }
            runOnUiThread(() -> {
                if (!isFinishing()) {
                    diagOutput.setText(sb.length() == 0 ? "(no output)" : sb.toString());
                    Engine.logSafe("diagnostics run: " + kind);
                }
            });
        });
    }

    private void exportLogs() {
        String text = Engine.log.snapshot();
        if (text.trim().isEmpty()) {
            Toast.makeText(this, "Log is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Blood Strike Profiles log");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "Export logs"));
    }
}
