/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard.sample;

import android.app.Application;

import com.cookieejar.readingsguard.ReadingsGuard;

public class SampleApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        // Runs before any job, even in a fresh process, so the safety net always finds these.
        ReadingsGuard.init(new ReadingsGuard.Config()
                .onReading(Readings::record)
                .restartService(RecorderService.class));
    }
}
