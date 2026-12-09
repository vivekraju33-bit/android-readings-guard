/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import android.app.Service;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;

import java.util.List;

/**
 * Keeps an app's background readings going on phones that stop background apps.
 *
 * <p>Many phones (OnePlus, OPPO, realme, vivo, Xiaomi, Honor and others) stop an app's foreground service to save power.
 * Anything that records over time then gets silent gaps until the person opens the app again. ReadingsGuard adds a safety
 * net with Android's own job scheduler, which these phones still honour:
 * <ul>
 *   <li>a job about every 15 minutes, and another as soon as charging starts, both kept across reboots;</li>
 *   <li>when a job finds your service gone, it calls your {@link Callback} to take and save a reading, logs the gap, and
 *       tries to start your service again (Android allows that only in some cases);</li>
 *   <li>gap detection and a per-brand guide ({@link BrandGuide}) so you can show people which switches to turn on.</li>
 * </ul>
 *
 * <p>Setup, in {@code Application.onCreate()}:
 * <pre>{@code
 * ReadingsGuard.init(new ReadingsGuard.Config()
 *         .onReading(context -> MyRecorder.takeReading(context))
 *         .restartService(MyRecordingService.class));
 * }</pre>
 * Then call {@link #start} when recording is turned on, {@link #stop} when it is turned off, and from your service call
 * {@link #serviceStarted} in {@code onStartCommand}, {@link #beat} on every tick and {@link #serviceStopped} in
 * {@code onDestroy}.
 */
public final class ReadingsGuard {
    private ReadingsGuard() {}

    /** Takes and saves one reading. Runs on a background thread, with the app's context. */
    public interface Callback {
        void takeReading(Context context) throws Exception;
    }

    /** Settings for {@link #init}. */
    public static final class Config {
        Callback callback;
        Class<? extends Service> service;
        int periodicJobId = 7101, chargeJobId = 7102;
        long periodMillis = 15 * 60_000L;

        /** What to do when the service is gone: take and save a reading. */
        public Config onReading(Callback callback) { this.callback = callback; return this; }

        /** Your recording service. The job tries {@code startForegroundService} on it after a gap. */
        public Config restartService(Class<? extends Service> service) { this.service = service; return this; }

        /** Job ids, if 7101 and 7102 are already taken in your app. */
        public Config jobIds(int periodic, int charge) {
            if (periodic == charge) throw new IllegalArgumentException("job ids must differ");
            this.periodicJobId = periodic; this.chargeJobId = charge; return this;
        }

        /** How often the periodic job runs. Android's minimum is 15 minutes, and phones may run it later. */
        public Config period(long millis) { this.periodMillis = Math.max(15 * 60_000L, millis); return this; }
    }

    static final String PREFS = "readings_guard";
    static final String K_ENABLED = "enabled", K_BEAT = "beat", K_GAP_START = "gap_start", K_LOG = "gap_log",
            K_GUIDE_DONE = "guide_done", K_DONE_AT = "guide_done_at";

    private static volatile Config config = new Config();
    private static volatile boolean serviceRunning;

    /** Call once from {@code Application.onCreate()}, so the jobs find your callback even in a fresh process. */
    public static void init(Config c) { config = c == null ? new Config() : c; }

    static Config config() { return config; }

    static SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** Recording turned on: arm the safety net. */
    public static void start(Context c) {
        prefs(c).edit().putBoolean(K_ENABLED, true).putLong(K_BEAT, System.currentTimeMillis()).apply();
        ensure(c);
    }

    /** Recording turned off: cancel the safety net. */
    public static void stop(Context c) {
        prefs(c).edit().putBoolean(K_ENABLED, false).putLong(K_GAP_START, 0).apply();
        ensure(c);
    }

    public static boolean isEnabled(Context c) { return prefs(c).getBoolean(K_ENABLED, false); }

    /** Makes sure the jobs are scheduled (or cancelled when off). Safe to call often, e.g. in every onStart. */
    public static void ensure(Context c) {
        Config cfg = config;
        try {
            JobScheduler js = c.getSystemService(JobScheduler.class);
            if (js == null) return;
            if (!isEnabled(c)) {
                js.cancel(cfg.periodicJobId);
                js.cancel(cfg.chargeJobId);
                return;
            }
            ComponentName me = new ComponentName(c, ReadingsGuardJob.class);
            if (js.getPendingJob(cfg.periodicJobId) == null)
                js.schedule(new JobInfo.Builder(cfg.periodicJobId, me).setPeriodic(cfg.periodMillis).setPersisted(true).build());
            // The "charging started" trigger is armed only while unplugged, or it would fire straight away.
            if (js.getPendingJob(cfg.chargeJobId) == null && !pluggedNow(c))
                js.schedule(new JobInfo.Builder(cfg.chargeJobId, me).setRequiresCharging(true).setPersisted(true).build());
        } catch (RuntimeException ignored) {
            // Some phones throw for job limits; the next call tries again.
        }
    }

    /** Call from your service's {@code onStartCommand}: closes any open gap and marks the service as running. */
    public static void serviceStarted(Context c) {
        serviceRunning = true;
        prefs(c).edit().putLong(K_GAP_START, 0).putLong(K_BEAT, System.currentTimeMillis()).apply();
        ensure(c);
    }

    /** Call from your service's {@code onDestroy}. */
    public static void serviceStopped() { serviceRunning = false; }

    /** Call on every tick of your service. Cheap: writes at most every 5 minutes. */
    public static void beat(Context c) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis();
        if (GapPolicy.beatDue(p.getLong(K_BEAT, 0), now)) p.edit().putLong(K_BEAT, now).apply();
    }

    /** Gaps in the last 3 days, oldest first. */
    public static List<GapPolicy.Gap> recentGaps(Context c) {
        return GapPolicy.recent(prefs(c).getString(K_LOG, ""), System.currentTimeMillis());
    }

    /** The latest gap, or null. */
    public static GapPolicy.Gap lastGap(Context c) { return GapPolicy.last(prefs(c).getString(K_LOG, "")); }

    /** Show your "keep readings running" guide now? See {@link GapPolicy#showGuide}. */
    public static boolean shouldShowGuide(Context c) {
        SharedPreferences p = prefs(c);
        return GapPolicy.showGuide(BrandFamily.current(), p.getBoolean(K_GUIDE_DONE, false), p.getString(K_LOG, ""),
                p.getLong(K_DONE_AT, 0), System.currentTimeMillis(), isEnabled(c));
    }

    /** The person tapped Done on your guide. It comes back only after a new gap. */
    public static void guideDone(Context c) {
        prefs(c).edit().putBoolean(K_GUIDE_DONE, true).putLong(K_DONE_AT, System.currentTimeMillis()).apply();
    }

    static boolean pluggedNow(Context c) {
        try {
            Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            return i != null && i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** What a job run does. Runs on a background thread. */
    static void check(Context c) {
        if (!isEnabled(c)) return;
        ensure(c); // re-arms the charging trigger once unplugged
        if (serviceRunning) return;
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis(), beat = p.getLong(K_BEAT, 0);
        if (GapPolicy.isGap(true, false, beat, now)) {
            long start = p.getLong(K_GAP_START, 0);
            if (start <= 0 || start < beat) start = beat;
            p.edit().putLong(K_GAP_START, start).putString(K_LOG, GapPolicy.logGap(p.getString(K_LOG, ""), start, now)).apply();
        }
        Config cfg = config;
        if (cfg.callback != null) {
            try {
                cfg.callback.takeReading(c);
            } catch (Throwable ignored) {
                // a failing reading must not stop the safety net
            }
        }
        if (cfg.service != null) {
            try {
                c.startForegroundService(new Intent(c, cfg.service));
            } catch (Exception ignored) {
                // Android 12+ blocks most background starts; the next job run tries again.
            }
        }
    }
}
