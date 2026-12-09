/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The decisions behind the safety net, in plain Java so they can be tested without a phone.
 *
 * <p>The recording service leaves a "heartbeat" every few minutes. When the safety-net job runs and finds the service gone
 * and no heartbeat for {@link #GAP_AFTER_MILLIS}, the phone stopped the app: that stretch is logged as a gap. Gaps are
 * kept as a short text log ("start-end,start-end") so they survive process death in SharedPreferences.
 */
public final class GapPolicy {
    private GapPolicy() {}

    /** The service writes a heartbeat at most this often (keeps disk writes cheap). */
    public static final long BEAT_EVERY_MILLIS = 5 * 60_000L;
    /** No heartbeat for this long while recording should be on means the phone stopped it. */
    public static final long GAP_AFTER_MILLIS = 20 * 60_000L;
    /** Gaps older than this no longer count as "recent". */
    public static final long WINDOW_MILLIS = 3L * 24 * 3600_000L;
    /** The log keeps at most this many gaps. */
    public static final int MAX_LOG = 12;

    /** A stretch of time with no readings. */
    public static final class Gap {
        public final long startMillis, endMillis;
        public Gap(long startMillis, long endMillis) { this.startMillis = startMillis; this.endMillis = endMillis; }
        public long durationMillis() { return endMillis - startMillis; }
        @Override public String toString() { return "Gap(" + startMillis + "-" + endMillis + ")"; }
    }

    /** Time for a new heartbeat? Also true if the clock moved backwards. */
    public static boolean beatDue(long lastBeat, long now) {
        return lastBeat <= 0 || now < lastBeat || now - lastBeat >= BEAT_EVERY_MILLIS;
    }

    /** Recording should be on, the service isn't running, and it has been quiet too long. */
    public static boolean isGap(boolean enabled, boolean serviceRunning, long lastBeat, long now) {
        return enabled && !serviceRunning && lastBeat > 0 && now > lastBeat && now - lastBeat > GAP_AFTER_MILLIS;
    }

    /** Adds a gap to the log. A gap that is still going (same start) extends its entry instead of adding a new one. */
    public static String logGap(String log, long start, long now) {
        List<long[]> g = parseRaw(log);
        if (!g.isEmpty() && g.get(g.size() - 1)[0] == start) g.get(g.size() - 1)[1] = now;
        else g.add(new long[]{start, now});
        while (g.size() > MAX_LOG) g.remove(0);
        StringBuilder b = new StringBuilder();
        for (long[] x : g) {
            if (b.length() > 0) b.append(',');
            b.append(x[0]).append('-').append(x[1]);
        }
        return b.toString();
    }

    /** Reads the log. Damaged entries are skipped, never thrown. */
    public static List<Gap> parse(String log) {
        List<Gap> out = new ArrayList<>();
        for (long[] x : parseRaw(log)) out.add(new Gap(x[0], x[1]));
        return Collections.unmodifiableList(out);
    }

    private static List<long[]> parseRaw(String log) {
        List<long[]> g = new ArrayList<>();
        if (log == null || log.isEmpty()) return g;
        for (String p : log.split(",")) {
            String[] ab = p.split("-");
            if (ab.length != 2) continue;
            try {
                long a = Long.parseLong(ab[0].trim()), b = Long.parseLong(ab[1].trim());
                if (a > 0 && b >= a) g.add(new long[]{a, b});
            } catch (NumberFormatException ignored) {
                // skip damaged entry
            }
        }
        return g;
    }

    /** Gaps that ended within the last {@link #WINDOW_MILLIS}. */
    public static List<Gap> recent(String log, long now) {
        List<Gap> out = new ArrayList<>();
        for (Gap x : parse(log)) if (now - x.endMillis <= WINDOW_MILLIS && x.endMillis <= now + 60_000) out.add(x);
        return Collections.unmodifiableList(out);
    }

    /** The most recent gap, or null. */
    public static Gap last(String log) {
        List<Gap> g = parse(log);
        return g.isEmpty() ? null : g.get(g.size() - 1);
    }

    /**
     * Should the app show its "keep readings running" guide? Once from day one on brands known to stop apps (until the
     * user taps Done), and on any phone after a gap that happened since the user last tapped Done.
     *
     * @param family {@link BrandFamily#family} of this phone ("" for brands that don't stop apps)
     */
    public static boolean showGuide(String family, boolean guideDone, String log, long doneAt, long now, boolean enabled) {
        if (!enabled) return false;
        Gap last = last(log);
        boolean newGap = !recent(log, now).isEmpty() && last != null && last.endMillis > doneAt;
        boolean firstRun = family != null && !family.isEmpty() && !guideDone;
        return newGap || firstRun;
    }
}
