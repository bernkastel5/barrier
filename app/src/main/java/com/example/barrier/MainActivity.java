package com.example.barrier;

import android.Manifest;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_POST_NOTIF = 100;

    private TextView statusText;
    private Button toggleMonitor;
    private RecyclerView list;
    private AppListAdapter adapter;
    private boolean accessibilitySkipped = false;
    private boolean batteryRequested = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.status_text);
        list = findViewById(R.id.app_list);
        list.setLayoutManager(new LinearLayoutManager(this));

        adapter = new AppListAdapter((pkg, marked) -> {
            Set<String> s = new HashSet<>(Prefs.getMarked(this));
            if (marked) s.add(pkg);
            else s.remove(pkg);
            Prefs.setMarked(this, s);
        });
        list.setAdapter(adapter);

        findViewById(R.id.button_permissions).setOnClickListener(v -> openPermissionSettings());
        toggleMonitor = findViewById(R.id.button_toggle_monitor);
        toggleMonitor.setOnClickListener(v -> toggleMonitoring());

        loadApps();
        updateUi();
        requestPostNotification();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Permissions may have changed in Settings; refresh everything.
        loadApps();
        updateUi();
    }

    private void loadApps() {
        android.content.pm.PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
        Set<String> marked = Prefs.getMarked(this);
        String self = getPackageName();
        List<AppListAdapter.AppInfo> infos = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName;
            // Skip ourselves and duplicate launcher entries of the same app.
            if (pkg.equals(self) || !seen.add(pkg)) continue;
            CharSequence label = ri.loadLabel(pm);
            android.graphics.drawable.Drawable icon = ri.loadIcon(pm);
            infos.add(new AppListAdapter.AppInfo(pkg, label, icon, marked.contains(pkg)));
        }
        Collections.sort(infos, (a, b) -> String.CASE_INSENSITIVE_ORDER
                .compare(a.label.toString(), b.label.toString()));
        adapter.setItems(infos);
    }

    private void updateUi() {
        boolean overlay = Settings.canDrawOverlays(this);
        boolean usage = isUsageAccessGranted();
        boolean running = Prefs.isMonitoringEnabled(this) && isServiceRunning();

        StringBuilder sb = new StringBuilder();
        sb.append("Разрешения:\n");
        sb.append(overlay ? "✓ " : "✗ ").append("Наложение поверх окон\n");
        sb.append(usage ? "✓ " : "✗ ").append("Доступ к использованию\n");
        sb.append(isAccessibilityServiceEnabled() ? "✓ " : "○ ")
                .append("Спец. возможности (необязательно)\n");
        sb.append("Мониторинг: ").append(running ? "включён" : "выключен");
        statusText.setText(sb.toString());

        toggleMonitor.setText(running ? "Остановить мониторинг" : "Запустить мониторинг");
    }

    private boolean isUsageAccessGranted() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void openPermissionSettings() {
        // Open one settings screen at a time; onResume() refreshes the status
        // when the user returns, so repeated taps walk through what is missing.
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (!isUsageAccessGranted()) {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            return;
        }
        if (!isAccessibilityServiceEnabled() && !accessibilitySkipped) {
            showAccessibilityGuidance();
            return;
        }
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())
                && !batteryRequested) {
            batteryRequested = true;
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
                return;
            } catch (Exception ignored) {
                // Fall through to the completion toast.
            }
        }
        Toast.makeText(this, R.string.all_permissions_set, Toast.LENGTH_LONG).show();
    }

    private boolean isAccessibilityServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        ComponentName component = new ComponentName(this, BarrierAccessibilityService.class);
        return enabled.contains(component.flattenToString())
                || enabled.contains(component.flattenToShortString());
    }

    private void showAccessibilityGuidance() {
        // Android 13+ gates accessibility for sideloaded apps behind a
        // "restricted settings" toggle in App info. Explain that extra step
        // and let the user skip it: UsageStats polling alone is enough to run.
        new AlertDialog.Builder(this)
                .setTitle(R.string.accessibility_dialog_title)
                .setMessage(R.string.accessibility_dialog_message)
                .setPositiveButton(R.string.accessibility_open_settings, (dialog, which) ->
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton(R.string.accessibility_skip, (dialog, which) ->
                        accessibilitySkipped = true)
                .show();
    }

    private void toggleMonitoring() {
        if (Prefs.isMonitoringEnabled(this)) {
            Prefs.setMonitoringEnabled(this, false);
            Intent i = new Intent(this, MonitorService.class);
            i.setAction(MonitorService.ACTION_STOP);
            startService(i);
        } else {
            if (!Settings.canDrawOverlays(this) || !isUsageAccessGranted()) {
                openPermissionSettings();
                Toast.makeText(this, R.string.grant_permissions_first, Toast.LENGTH_LONG).show();
                updateUi();
                return;
            }
            Prefs.setMonitoringEnabled(this, true);
            startForegroundService(new Intent(this, MonitorService.class));
        }
        updateUi();
    }

    private boolean isServiceRunning() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo s : am.getRunningServices(Integer.MAX_VALUE)) {
            if (MonitorService.class.getName().equals(s.service.getClassName())) return true;
        }
        return false;
    }

    private void requestPostNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIF);
            }
        }
    }
}
