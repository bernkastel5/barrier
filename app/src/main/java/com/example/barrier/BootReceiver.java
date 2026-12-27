package com.example.barrier;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restarts monitoring after reboot or app update, but only if the user had it on.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            if (Prefs.isMonitoringEnabled(context)) {
                context.startForegroundService(new Intent(context, MonitorService.class));
            }
        }
    }
}
