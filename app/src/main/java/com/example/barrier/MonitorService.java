package com.example.barrier;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import java.util.List;

/**
 * Foreground service that polls the foreground app via UsageStatsManager and, when a
 * guarded app comes to the front, asks BarrierController to show the barrier.
 *
 * This is the primary detection path and works without the accessibility service.
 */
public class MonitorService extends Service {

    public static final String ACTION_START = "com.example.barrier.action.START";
    public static final String ACTION_STOP = "com.example.barrier.action.STOP";

    private static final String CHANNEL_ID = "barrier_monitor";
    private static final long POLL_MS = 300;

    private Handler handler;
    private Runnable poll;
    private boolean running = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(1, buildNotification());

        if (!running) {
            running = true;
            handler = new Handler(Looper.getMainLooper());
            poll = new Runnable() {
                @Override
                public void run() {
                    tick();
                    handler.postDelayed(this, POLL_MS);
                }
            };
            handler.post(poll);
        }
        return START_STICKY;
    }

    private void tick() {
        BarrierController.considerForeground(this, getForegroundPackage());
    }

    private String getForegroundPackage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return null;
        long now = System.currentTimeMillis();
        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 5000, now);
        if (stats == null || stats.isEmpty()) return null;
        String recent = null;
        long lastTime = 0;
        for (UsageStats s : stats) {
            if (s.getLastTimeUsed() > lastTime) {
                lastTime = s.getLastTimeUsed();
                recent = s.getPackageName();
            }
        }
        return recent;
    }

    private Notification buildNotification() {
        createChannel();
        Intent launch = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.monitor_notification))
                .setSmallIcon(R.drawable.ic_barrier)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(getString(R.string.monitor_notification));
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
