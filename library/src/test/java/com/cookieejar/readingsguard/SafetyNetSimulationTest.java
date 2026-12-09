/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

/**
 * Simulates 20,000 phones over about two days each, minute by minute. Some never stop the app; others stop the recording
 * service now and then, often, or stop it and also block restarts. The safety-net job runs about every 15 minutes (often
 * late, and skipped one time in ten) and when charging starts. This is a model of phone behaviour, not a measurement on
 * real devices.
 */
public class SafetyNetSimulationTest {
    static final long M = 60_000L;

    @Test public void readingsNeverStopForLongAndKindPhonesNeverLogGaps() {
        Random r = new Random(16);
        long falseGaps = 0, worstWait = 0, savedByNet = 0, worstWithoutNet = 0;
        for (int phone = 0; phone < 20_000; phone++) {
            int kind = r.nextInt(4); // 0 never kills, 1 kills about hourly, 2 kills often, 3 kills and blocks restarts
            boolean running = true;
            long t = 1_765_000_000_000L, beat = t, lastReading = t, lastServiceReading = t, nextJob = t + 15 * M, gapStart = 0;
            String log = "";
            for (int step = 0; step < 3000; step++) {
                t += M;
                if (running) {
                    if (GapPolicy.beatDue(beat, t)) beat = t;
                    lastReading = t;
                    lastServiceReading = t;
                    double killChance = kind == 0 ? 0 : kind == 1 ? 1.0 / 60 : kind == 2 ? 1.0 / 12 : 1.0 / 30;
                    if (r.nextDouble() < killChance) running = false;
                }
                boolean chargingStarted = r.nextInt(240) == 0;
                if (t >= nextJob || chargingStarted) {
                    if (r.nextInt(10) == 0) { nextJob = t + 15 * M; continue; } // the phone skipped this run
                    if (!running) {
                        if (GapPolicy.isGap(true, false, beat, t)) {
                            gapStart = gapStart <= 0 || gapStart < beat ? beat : gapStart;
                            log = GapPolicy.logGap(log, gapStart, t);
                        }
                        lastReading = t;
                        savedByNet++;
                        boolean restarted = kind != 3 && r.nextInt(3) == 0; // Android allows the restart only sometimes
                        if (restarted) { running = true; beat = t; gapStart = 0; }
                    }
                    if (!chargingStarted) nextJob = t + 15 * M + r.nextInt(10) * M;
                }
                worstWait = Math.max(worstWait, t - lastReading);
                worstWithoutNet = Math.max(worstWithoutNet, t - lastServiceReading);
            }
            if (kind == 0 && !GapPolicy.parse(log).isEmpty()) falseGaps++;
        }
        assertEquals("phones that never stop the app must never log a gap", 0, falseGaps);
        assertTrue("worst wait between readings was " + worstWait / M + " min", worstWait <= 120 * M);
        System.out.println("SafetyNetSimulation: worst wait " + worstWait / M + " min with the safety net vs "
                + worstWithoutNet / M + " min without; " + savedByNet + " readings taken by the safety net");
    }
}
