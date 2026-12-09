# android-readings-guard

Maintained by Vivek Raju P (CookieeJar Technologies)

Keep background readings going on Android phones that stop background apps.

Many phones (OnePlus, OPPO, realme, vivo, iQOO, Xiaomi, Redmi, POCO, Honor, Huawei) stop an app's foreground service to save power, even with a notification showing. Any app that records something over time (battery, steps, location, sensors, network use) then gets **silent gaps** that last until the person opens the app again.

`android-readings-guard` is a small library (no dependencies) that:

- **adds a safety net**: Android's job scheduler, which these phones still honour, runs a job about every 15 minutes and again as soon as charging starts. Both survive reboots. When a job finds your recording service gone, it calls your code to take and save a reading, then tries to start your service again.
- **detects gaps**: it notices when readings stopped and for how long, so you can show it honestly instead of drawing a flat line.
- **guides people to the right switches**: it has per-brand steps and opens the closest settings screen, because no app can turn these switches on for itself.

It was extracted from [BATTERY LENS](https://vivekraju33-bit.github.io/), a free Android battery app by CookieeJar Technologies, where it was built to fix missing battery readings on OnePlus phones running OxygenOS 16.

## What it can and can't do

- It **can** keep readings coming at least every 15 minutes or so, and record when the phone paused your app.
- It **can't** stop the phone from closing your app. For minute-by-minute recording on these brands, people still need to turn on the maker's own switches. Use `BrandGuide` to show them which.
- Restarting your service from the background is **often blocked** on Android 12 and later. The library tries, catches the refusal, and tries again on the next run. Your callback still takes a reading every time, so data keeps coming either way.
- Phones may run jobs late or skip a run. In the included simulation (20,000 modelled phones; a model, not real-device measurements), the longest wait between readings stayed under 2 hours, against "until the app is opened again" without the library.

## Install

With [JitPack](https://jitpack.io), in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories { google(); mavenCentral(); maven("https://jitpack.io") }
}
```

and in your app's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.vivekraju33-bit:android-readings-guard:0.1.0")
}
```

Requires minSdk 26. The library's manifest adds the job service, a boot receiver, and `RECEIVE_BOOT_COMPLETED` (needed for jobs that survive a restart).

## Use

**1. Tell it how to take a reading**, in `Application.onCreate()`. This runs before any job, even in a fresh process:

```java
ReadingsGuard.init(new ReadingsGuard.Config()
        .onReading(context -> MyRecorder.takeReading(context))  // runs on a background thread
        .restartService(MyRecordingService.class));            // optional
```

**2. Turn it on and off with your recording:**

```java
ReadingsGuard.start(context);   // when the person turns recording on
ReadingsGuard.stop(context);    // when they turn it off
ReadingsGuard.ensure(context);  // safe to call often, e.g. in Activity.onStart()
```

**3. Let your service report in:**

```java
// onStartCommand
ReadingsGuard.serviceStarted(this);
// on every tick (writes at most every 5 minutes)
ReadingsGuard.beat(this);
// onDestroy
ReadingsGuard.serviceStopped();
```

**4. Show the guide when it matters:**

```java
if (ReadingsGuard.shouldShowGuide(context)) {
    // Shown once from day one on brands known to stop apps, and on any phone after a new gap.
    show(BrandGuide.steps());                                   // e.g. OnePlus: "In App info › Battery usage, turn on…"
    button("Open app settings", () -> BrandGuide.openSettings(activity));
    if (!BrandGuide.isUnrestricted(context))
        button("Battery optimisation", () -> BrandGuide.openBatteryOptimisation(activity));
    button("Done", () -> ReadingsGuard.guideDone(context));
}
```

`ReadingsGuard.recentGaps(context)` and `ReadingsGuard.lastGap(context)` give you the gaps from the last 3 days.

## Notes

- **Job ids**: the library uses 7101 and 7102 by default. If your app already uses those ids, change them with `Config.jobIds(a, b)`.
- **Safety**: `BrandGuide.openSettings` opens a maker's own screen (Xiaomi, vivo) only if that package is a preinstalled system app, so a look-alike app is never launched. Otherwise it opens Android's App info.
- **Play policy**: `openBatteryOptimisation` opens the battery optimisation list. It does not use the one-tap `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` prompt, which Google Play allows only for some kinds of apps.
- **Privacy**: the library stores only timestamps (heartbeat and gaps) in the app's private preferences. It sends nothing anywhere.

## Sample

The `sample` app records the battery level every minute with a foreground service and uses every part of the library. Run it on a OnePlus, vivo or Xiaomi phone, lock the screen for a few hours, and compare the readings and gaps with the guard on and off.

## Build and test

```
./gradlew :library:testDebugUnitTest :library:lintDebug :sample:assembleDebug
```

The tests cover the gap rules, damaged saved data, brand detection for 12 maker/brand combinations, the per-brand steps, and the 20,000-phone simulation.

## Contributing

Phone makers change their background rules with almost every OS update. Reports and pull requests are very welcome, especially:

- the exact settings path on a phone and OS version the guide doesn't cover yet;
- logs showing when the safety-net jobs ran, or didn't run, on a particular brand.

Please open an issue with the phone model, Android version and the maker's OS version (e.g. OxygenOS 16, HyperOS 2).

## License

Apache License 2.0. See [LICENSE](LICENSE). Copyright 2026 CookieeJar Technologies.
