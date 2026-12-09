/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard.sample;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.BatteryManager;

/** A tiny store of battery readings: the last 50, as "time:level" pairs. */
final class Readings {
    private Readings() {}

    static synchronized void record(Context c) {
        BatteryManager bm = c.getSystemService(BatteryManager.class);
        int level = bm == null ? -1 : bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        SharedPreferences p = c.getSharedPreferences("readings", Context.MODE_PRIVATE);
        String old = p.getString("log", "");
        String log = System.currentTimeMillis() + ":" + level + (old.isEmpty() ? "" : "," + old);
        String[] parts = log.split(",");
        if (parts.length > 50) log = String.join(",", java.util.Arrays.copyOf(parts, 50));
        p.edit().putString("log", log).apply();
    }

    static String[] latest(Context c) {
        String log = c.getSharedPreferences("readings", Context.MODE_PRIVATE).getString("log", "");
        return log.isEmpty() ? new String[0] : log.split(",");
    }
}
