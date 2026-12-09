/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard.sample;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import com.cookieejar.readingsguard.ReadingsGuard;

/** Records the battery level every minute while running. Phones that stop background apps will stop this; the guard covers the gaps. */
public class RecorderService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            Readings.record(RecorderService.this);
            ReadingsGuard.beat(RecorderService.this);
            handler.postDelayed(this, 60_000);
        }
    };

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!ReadingsGuard.isEnabled(this)) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("rec", getString(R.string.channel), NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "rec")
                .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
                .setContentTitle("Recording battery level")
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        ReadingsGuard.serviceStarted(this);
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        ReadingsGuard.serviceStopped();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
