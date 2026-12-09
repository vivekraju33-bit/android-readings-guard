/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class BrandTest {
    @Test public void families() {
        String[][] cases = {
                {"OnePlus", "OnePlus", BrandFamily.OPPO, "OnePlus"},
                {"OPPO", "OPPO", BrandFamily.OPPO, "OPPO"},
                {"realme", "realme", BrandFamily.OPPO, "realme"},
                {"vivo", "iQOO", BrandFamily.VIVO, "vivo"},
                {"Xiaomi", "Redmi", BrandFamily.XIAOMI, "Xiaomi"},
                {"Xiaomi", "POCO", BrandFamily.XIAOMI, "Xiaomi"},
                {"HONOR", "HONOR", BrandFamily.HONOR, "Honor"},
                {"HUAWEI", "HUAWEI", BrandFamily.HONOR, "Honor"},
                {"samsung", "samsung", BrandFamily.NONE, ""},
                {"Google", "google", BrandFamily.NONE, ""},
                {"motorola", "motorola", BrandFamily.NONE, ""},
                {null, null, BrandFamily.NONE, ""},
        };
        for (String[] c : cases) {
            assertEquals(c[0] + "/" + c[1], c[2], BrandFamily.family(c[0], c[1]));
            assertEquals(c[0] + "/" + c[1], c[3], BrandFamily.label(c[0], c[1]));
        }
    }

    @Test public void everyFamilyHasItsOwnSteps() {
        String generic = BrandGuide.steps(BrandFamily.NONE);
        for (String f : new String[]{BrandFamily.OPPO, BrandFamily.VIVO, BrandFamily.XIAOMI, BrandFamily.HONOR}) {
            assertFalse(BrandGuide.steps(f).isEmpty());
            assertNotEquals(f, generic, BrandGuide.steps(f));
        }
        assertEquals(generic, BrandGuide.steps(null));
        assertEquals(generic, BrandGuide.steps("unknown"));
    }
}
