/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GapPolicyTest {
    static final long M = 60_000L, H = 3_600_000L, NOW = 1_765_000_000_000L;

    @Test public void heartbeatEveryFiveMinutesAndAfterClockChange() {
        assertTrue(GapPolicy.beatDue(0, NOW));
        assertFalse(GapPolicy.beatDue(NOW - 2 * M, NOW));
        assertTrue(GapPolicy.beatDue(NOW - 6 * M, NOW));
        assertTrue("clock moved back", GapPolicy.beatDue(NOW + M, NOW));
    }

    @Test public void gapOnlyWhenServiceGoneAndQuietTooLong() {
        assertFalse("running service is never a gap", GapPolicy.isGap(true, true, NOW - 5 * H, NOW));
        assertFalse(GapPolicy.isGap(true, false, NOW - 10 * M, NOW));
        assertTrue(GapPolicy.isGap(true, false, NOW - 25 * M, NOW));
        assertFalse("recording off", GapPolicy.isGap(false, false, NOW - 5 * H, NOW));
        assertFalse("never started", GapPolicy.isGap(true, false, 0, NOW));
        assertFalse("clock moved back", GapPolicy.isGap(true, false, NOW + H, NOW));
    }

    @Test public void continuingGapExtendsItsEntry() {
        String log = GapPolicy.logGap("", NOW - 3 * H, NOW - 2 * H);
        log = GapPolicy.logGap(log, NOW - 3 * H, NOW - H);
        assertEquals(1, GapPolicy.parse(log).size());
        assertEquals(2 * H, GapPolicy.last(log).durationMillis());
        log = GapPolicy.logGap(log, NOW - 30 * M, NOW);
        assertEquals(2, GapPolicy.parse(log).size());
        assertEquals(2, GapPolicy.recent(log, NOW).size());
    }

    @Test public void logStaysSmallAndOnlyRecentGapsCount() {
        String big = "";
        for (int i = 0; i < 40; i++) big = GapPolicy.logGap(big, NOW - (200 - i) * H, NOW - (200 - i) * H + 30 * M);
        assertEquals(GapPolicy.MAX_LOG, GapPolicy.parse(big).size());
        assertTrue(GapPolicy.recent(big, NOW).isEmpty());
        String log = GapPolicy.logGap("", NOW - H, NOW);
        assertTrue(GapPolicy.recent(log, NOW + 4 * 24 * H).isEmpty());
    }

    @Test public void damagedLogIsIgnoredNotThrown() {
        assertEquals(1, GapPolicy.parse("garbage,1-,-5,9-3,a-b,,12-12").size());
        assertTrue(GapPolicy.parse(null).isEmpty());
        assertNull(GapPolicy.last(""));
    }

    @Test public void guideRules() {
        String log = GapPolicy.logGap("", NOW - 3 * H, NOW - H);
        assertTrue("known brands: from day one", GapPolicy.showGuide(BrandFamily.OPPO, false, "", 0, NOW, true));
        assertFalse("known brands: until Done", GapPolicy.showGuide(BrandFamily.OPPO, true, "", 0, NOW, true));
        assertFalse("other brands: nothing on day one", GapPolicy.showGuide(BrandFamily.NONE, false, "", 0, NOW, true));
        assertTrue("any phone: after a gap", GapPolicy.showGuide(BrandFamily.NONE, true, log, 0, NOW, true));
        assertFalse("until Done", GapPolicy.showGuide(BrandFamily.NONE, true, log, NOW, NOW, true));
        String later = GapPolicy.logGap(log, NOW + H, NOW + 2 * H);
        assertTrue("a new gap after Done shows it again", GapPolicy.showGuide(BrandFamily.NONE, true, later, NOW, NOW + 2 * H, true));
        assertFalse("nothing while recording is off", GapPolicy.showGuide(BrandFamily.OPPO, false, log, 0, NOW, false));
    }
}
