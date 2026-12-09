/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import android.os.Build;

import java.util.Locale;

/**
 * Groups phone makers that stop background apps with their own extra switches, on top of Android's battery optimisation.
 * Brands sharing a settings layout share a family (OnePlus, OPPO and realme all run ColorOS-based settings).
 */
public final class BrandFamily {
    private BrandFamily() {}

    public static final String XIAOMI = "xiaomi"; // Xiaomi, Redmi, POCO (MIUI / HyperOS)
    public static final String VIVO = "vivo";     // vivo, iQOO (Funtouch / OriginOS)
    public static final String OPPO = "oppo";     // OnePlus, OPPO, realme (OxygenOS / ColorOS / realme UI)
    public static final String HONOR = "honor";   // Honor, Huawei (MagicOS / EMUI)
    /** Any other maker: no extra switches known. */
    public static final String NONE = "";

    /** The family for a maker and brand, as in {@link Build#MANUFACTURER} and {@link Build#BRAND}. */
    public static String family(String manufacturer, String brand) {
        String m = ((manufacturer == null ? "" : manufacturer) + " " + (brand == null ? "" : brand)).toLowerCase(Locale.ROOT);
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) return XIAOMI;
        if (m.contains("vivo") || m.contains("iqoo")) return VIVO;
        if (m.contains("oneplus") || m.contains("oppo") || m.contains("realme")) return OPPO;
        if (m.contains("honor") || m.contains("huawei")) return HONOR;
        return NONE;
    }

    /** A name to show people ("OnePlus", "vivo"...), or "" for {@link #NONE}. */
    public static String label(String manufacturer, String brand) {
        switch (family(manufacturer, brand)) {
            case XIAOMI: return "Xiaomi";
            case VIVO: return "vivo";
            case HONOR: return "Honor";
            case OPPO: {
                String m = (manufacturer == null ? "" : manufacturer).toLowerCase(Locale.ROOT);
                return m.contains("oneplus") ? "OnePlus" : m.contains("realme") ? "realme" : "OPPO";
            }
            default: return "";
        }
    }

    /** This phone's family. */
    public static String current() { return family(Build.MANUFACTURER, Build.BRAND); }

    /** This phone's brand name for people, or "". */
    public static String currentLabel() { return label(Build.MANUFACTURER, Build.BRAND); }
}
