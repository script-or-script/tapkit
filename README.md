<div align="center">

<img src="assets/banner.png" alt="TAP KIT — Android UI surface testing kit" width="100%">

**Android UI surface testing kit**

</div>

---

## What it is

TAP KIT is an Android app that exercises the **UI surface** of any other app
installed on the same device. It lists the packages, you pick a target on
screen, and the chosen vector runs against it. There is no target package
written in the code, in the manifest or in the build output.

Built for security assessments of mobile applications: when you need to prove
what an app does — or fails to do — when another app draws over it, listens
to it, or sits in its task stack.

<div align="center">
<img src="assets/screens/01-overlay.png" width="46%" alt="Confirmation card drawn over the target app">
<img src="assets/screens/02-taptrap.png" width="46%" alt="Screen hold during the transition">
<img src="assets/screens/03-hijack.png" width="46%" alt="Activity inside the target task stack">
<img src="assets/screens/04-a11y.png" width="46%" alt="What an accessibility service reads from the target">
</div>

*Figures captured against [OVAA](https://github.com/oversecured/ovaa) and
[AndroGoat](https://github.com/satishpatnayak/AndroGoat), both open-source
training apps. No client or personal data.*

> **Authorised testing only.** Use it on devices you control and on apps you
> have written permission to test. Every vector here is an attack that a real
> adversary uses; running them against an app you do not own may be a crime.

## Vectors

| Vector | What it proves | Target chosen |
|---|---|---|
| **Overlay / tapjacking** | Whether the target declares `HIDE_OVERLAY_WINDOWS` or filters obscured touches. Without either, a touch the user believes landed on their screen is delivered to the app underneath. | on screen, at runtime |
| **Tap trap** | Whether the target accepts a sensitive action during an animated transition, while the previous window still absorbs the touch. | on screen, at runtime |
| **Accessibility** | Whether the target declares `android:accessibilityDataSensitive` and keeps credential fields out of the accessibility tree. Without it, a common accessibility service reads everything on screen. | on screen, at runtime |
| **Task hijack** | Whether the target is protected against a same-affinity activity entering its task stack (StrandHogg). | fixed in the build¹ |

¹ `taskAffinity` is a manifest attribute — it cannot change in an installed
app. The kit can point at any target at runtime for the first three vectors;
for task hijack the affinity has to be baked in, which is why it ships as a
separate build (`-Target <package>`).

## Android versions

**`minSdkVersion 21`, `targetSdkVersion 34` — runs from Android 5.0 (API 21) to Android 17 (API 37).** The
compatibility work is in the code, not just the manifest:

| API level | Handling |
|---|---|
| `TYPE_APPLICATION_OVERLAY` (26+) | falls back to `TYPE_PHONE` below 26 |
| `AccessibilityNodeInfo.getHintText()` (26+) | guarded — returns `null` below 26 |
| `QUERY_ALL_PACKAGES` (30+) | below 30 the package list is complete without it |


## Known limitations

Stated up front, because a testing tool that hides its limits wastes your time:

- **Overlay needs the permission granted.** `SYSTEM_ALERT_WINDOW` is not
  grantable at install. Grant it in *Settings → Apps → Special access → Display
  over other apps*, or with `adb shell appops set dev.tapkit
  SYSTEM_ALERT_WINDOW allow`. Without it the layer silently does not appear —
  the log line `addView falhou` is the tell.
- **Modern targets may simply win.** An app on Android 12+ that calls
  `setHideOverlayWindows(true)` will not show the overlay at all. That is not a
  failure of the kit — it is the result you are there to record.
- **Tap trap is timing-dependent.** The transition window is short and the
  vector is the least deterministic of the four. Treat a negative as "not
  reproduced in this run", not as "protected".
- **Task hijack fails silently on modern Android.** Newer platform versions
  tightened task affinity handling. If the hijacked activity opens but stays in
  the kit's own task, that is the platform, not the target.
- **Accessibility requires a manual toggle** in Settings and is visible to the
  user — the service shows up in the accessibility list while enabled.
- **The kit does not bypass root or RASP detection.** It is a UI-surface tool;
  it does not hide itself, and an app that enumerates installed packages or
  refuses to run on a rooted device may notice it.
- **Not every vector has been validated end-to-end.** Treat tap trap, task
  hijack and accessibility as implemented and documented, not as guarantees —
  verify each on your own device and target before reporting a result from it.

## Why this shape, and not the obvious one

The usual way to test these vectors is a bespoke app per engagement: change the
target package, rebuild, install, repeat. That has three costs — the target
package leaks into the artefact, the build has to travel with the tester, and a
new app is needed for every assessment.

TAP KIT inverts it: **one binary, target chosen on the device.** The only thing
that cannot follow that design is `taskAffinity`, which is why that vector
alone is a build-time parameter. Everything else — overlay, tap trap,
accessibility — is resolved on screen.

The alternative of scripting the vectors over `adb` avoids an app entirely, but
then the overlay is not really the app's own window and the result does not
prove what a malicious app could do. Keeping it as a real installed app is the
point.

## Install

Grab the signed APK from **[Releases](../../releases/latest)**:

```bash
adb install -r tapkit.apk
adb shell am start -n dev.tapkit/.ManagerActivity
```

Then: pick a target, choose a vector.

### Overlay

```bash
adb shell appops set dev.tapkit SYSTEM_ALERT_WINDOW allow
adb logcat -s POC-OVERLAY
```

### Tap trap

```bash
adb logcat -s POC-TAPT
```

### Accessibility

1. *Settings → Accessibility → TAP KIT → enable*.
2. Open the target app.
3. Read what the tree exposes:

```bash
adb logcat -s POC-A11Y
```

### Task hijack

```bash
./build.ps1 -Target <target.package>
adb install -r -d out/tapkit-hijack.apk
adb shell am start -n dev.tapkit/.HijackActivity
adb shell dumpsys activity activities | grep -A2 <target.package>
```

## Build

Only needed if you change the code. No Gradle: `javac` + `d8` + `aapt2` +
`zipalign` + `apksigner`.

```powershell
./build.ps1
# out/tapkit.apk           — manager, covers overlay / trap / accessibility
```

```powershell
./build.ps1 -Target com.example.app
# out/tapkit-hijack.apk    — with that target's taskAffinity
```

Requirements: JDK 17+, Android SDK with build-tools and a platform. See
[docs/BUILD.md](docs/BUILD.md) for the signing key, the environment traps and
how to reproduce a release.

## Cleanup

```bash
adb shell appops set dev.tapkit SYSTEM_ALERT_WINDOW default
adb uninstall dev.tapkit
```

## Layout

```
app/
  AndroidManifest.xml          affinity placeholder __AFFINITY__
  res/mipmap-*/ic_launcher.png icon, five densities
  res/xml/a11y_config.xml      accessibility service configuration
  res/anim/hold.xml            6 s hold for the tap-trap transition
  src/dev/tapkit/
    ManagerActivity.java       package list and target choice
    OverlayActivity.java       overlay with FLAG_NOT_TOUCHABLE
    TrapActivity.java          transition hold
    A11yService.java           tree reader, scoped to the chosen target
    HijackActivity.java        task-affinity hijack
build.ps1
docs/BUILD.md
```

## License

MIT — see [LICENSE](LICENSE).
