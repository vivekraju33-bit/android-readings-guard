/*
 * Copyright 2026 CookieeJar Technologies
 * SPDX-License-Identifier: Apache-2.0
 */
package com.cookieejar.readingsguard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-arms the safety net after a restart or an app update. Declared in the library's manifest. */
public final class ReadingsGuardBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) ReadingsGuard.ensure(context);
    }
}
