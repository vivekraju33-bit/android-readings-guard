/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard.sample;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cookieejar.readingsguard.BrandFamily;
import com.cookieejar.readingsguard.BrandGuide;
import com.cookieejar.readingsguard.GapPolicy;
import com.cookieejar.readingsguard.ReadingsGuard;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    private LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        setContentView(sv);
    }

    @Override protected void onStart() {
        super.onStart();
        ReadingsGuard.ensure(this);
        render();
    }

    private void render() {
        box.removeAllViews();
        boolean on = ReadingsGuard.isEnabled(this);
        String brand = BrandFamily.currentLabel();
        text("Phone: " + (brand.isEmpty() ? "no extra switches known" : brand));
        button(on ? "Stop recording" : "Start recording", () -> {
            if (on) { ReadingsGuard.stop(this); stopService(new Intent(this, RecorderService.class)); }
            else { ReadingsGuard.start(this); startForegroundService(new Intent(this, RecorderService.class)); }
            render();
        });
        if (ReadingsGuard.shouldShowGuide(this)) {
            GapPolicy.Gap last = ReadingsGuard.lastGap(this);
            text(last != null && !ReadingsGuard.recentGaps(this).isEmpty()
                    ? "Your phone paused readings for about " + last.durationMillis() / 60_000 + " min."
                    : "Keep readings running on " + (brand.isEmpty() ? "this phone" : brand) + ":");
            text(BrandGuide.steps());
            button("Open app settings", () -> BrandGuide.openSettings(this));
            if (!BrandGuide.isUnrestricted(this)) button("Battery optimisation", () -> BrandGuide.openBatteryOptimisation(this));
            button("Done", () -> { ReadingsGuard.guideDone(this); render(); });
        }
        text("Gaps in the last 3 days: " + ReadingsGuard.recentGaps(this).size());
        text("Latest readings:");
        DateFormat f = DateFormat.getTimeInstance(DateFormat.SHORT);
        for (String r : Readings.latest(this)) {
            String[] tl = r.split(":");
            if (tl.length == 2) text(f.format(new Date(Long.parseLong(tl[0]))) + "  " + tl[1] + "%");
        }
    }

    private void text(String s) { TextView t = new TextView(this); t.setText(s); t.setTextSize(16); t.setPadding(0, 8, 0, 8); box.addView(t); }

    private void button(String s, Runnable r) { Button btn = new Button(this); btn.setText(s); btn.setOnClickListener(v -> r.run()); box.addView(btn); }
}
