/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * What to tell people, and which settings screen to open, so their phone stops closing your app.
 *
 * <p>No app can turn these switches on for itself. The best an app can do is name the right switches for the phone in
 * front of the person and open the closest settings screen.
 */
public final class BrandGuide {
    private BrandGuide() {}

    /** Steps for a family, in plain English. Generic steps for {@link BrandFamily#NONE}. */
    public static String steps(String family) {
        switch (family == null ? "" : family) {
            case BrandFamily.OPPO:
                return "In App info › Battery usage, turn on “Allow background activity” and “Allow auto launch”. "
                        + "Then open Recent apps and lock this app with the padlock.";
            case BrandFamily.VIVO:
                return "In App info › Battery, allow high background power use, and turn on Autostart for this app. "
                        + "Then lock it in Recent apps.";
            case BrandFamily.XIAOMI:
                return "In App info, turn on Autostart and set Battery saver to “No restrictions”. "
                        + "Then lock this app in Recent apps.";
            case BrandFamily.HONOR:
                return "In App info › App launch, set this app to “Manage manually” and turn on Auto-launch, "
                        + "Secondary launch and Run in background.";
            default:
                return "In App info › Battery, choose “Unrestricted” (or turn off battery optimisation for this app).";
        }
    }

    /** Steps for this phone. */
    public static String steps() { return steps(BrandFamily.current()); }

    /**
     * Opens the best settings screen for this phone: the maker's own permission screen where one is known (Xiaomi, vivo),
     * otherwise Android's App info. A maker's screen is opened only if that package really is a preinstalled system app,
     * so a look-alike app installed by someone else is never launched.
     *
     * @return true if a screen was opened
     */
    public static boolean openSettings(Activity activity) {
        String pkg = activity.getPackageName();
        List<Intent> tries = new ArrayList<>();
        switch (BrandFamily.current()) {
            case BrandFamily.XIAOMI:
                tries.add(new Intent("miui.intent.action.APP_PERM_EDITOR")
                        .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                        .putExtra("extra_pkgname", pkg));
                tries.add(new Intent("miui.intent.action.APP_PERM_EDITOR")
                        .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.AppPermissionsEditorActivity")
                        .putExtra("extra_pkgname", pkg));
                break;
            case BrandFamily.VIVO:
                tries.add(new Intent().setClassName("com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity").putExtra("packagename", pkg));
                break;
            default:
                break;
        }
        tries.add(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)));
        for (Intent i : tries) {
            if (i.getComponent() != null && !isSystemPackage(activity, i.getComponent().getPackageName())) continue;
            try {
                activity.startActivity(i);
                return true;
            } catch (RuntimeException ignored) {
                // try the next screen
            }
        }
        return false;
    }

    /**
     * Opens Android's battery optimisation list, where people can choose "Don't optimise" for this app. This uses the
     * list screen, not the one-tap exemption request, which Google Play allows only for some kinds of apps.
     */
    public static boolean openBatteryOptimisation(Activity activity) {
        try {
            activity.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            return true;
        } catch (RuntimeException e) {
            return openSettings(activity);
        }
    }

    /** True if Android's own battery optimisation is already off for this app. Maker switches can't be read. */
    public static boolean isUnrestricted(Context c) {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (RuntimeException e) {
            return false;
        }
    }

    static boolean isSystemPackage(Context c, String pkg) {
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
            return (ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        } catch (Exception e) {
            return false;
        }
    }
}
