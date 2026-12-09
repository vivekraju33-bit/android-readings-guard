/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.Context;

/** The scheduled job behind {@link ReadingsGuard}. Declared in the library's manifest; you don't use it directly. */
public final class ReadingsGuardJob extends JobService {
    @Override
    public boolean onStartJob(final JobParameters params) {
        final Context c = getApplicationContext();
        final boolean chargeRun = params.getJobId() == ReadingsGuard.config().chargeJobId;
        new Thread(() -> {
            try {
                ReadingsGuard.check(c);
            } catch (Throwable ignored) {
                // never crash the app from a background job
            }
            // The charging trigger is one-shot: clear it, then arm it again for the next charge (only once unplugged).
            if (chargeRun) {
                try {
                    JobScheduler js = c.getSystemService(JobScheduler.class);
                    if (js != null) js.cancel(params.getJobId());
                } catch (RuntimeException ignored) {
                    // ignore
                }
            }
            jobFinished(params, false);
            if (chargeRun) ReadingsGuard.ensure(c);
        }, "readings-guard").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
