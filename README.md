<div align="center">

<img src="assets/banner.png" alt="TAP KIT — Android UI surface testing kit" width="100%">

**Android UI surface testing kit**

</div>

---

## What it is

TAP KIT is one Android app that attacks the **UI surface** of any other app on
the same phone. You pick the target from a list, tap a vector, and it runs. The
target's package name is never written into the code, the manifest or the APK.

I wrote it because proving these findings by hand is tedious. You end up
rebuilding a throwaway app for every engagement just to put a fake login screen
over the target, and then you have to throw it away. TAP KIT does the same thing
with one install, and the target can be changed on the device — no rebuild.

<div align="center">
<img src="assets/screens/01-overlay.png" width="46%" alt="Figure 1 — overlay card drawn over the target app">
<img src="assets/screens/02-taptrap.png" width="46%" alt="Figure 2 — screen hold during the transition">
</div>

<div align="center">
<img src="assets/screens/03-hijack.png" width="92%" alt="Figure 3 — task hijack on Android 8.0: one TaskRecord with the kit's activity stacked in the target's task">
</div>

<div align="center">
<img src="assets/screens/03b-strandhogg-recents.png" width="62%" alt="Figure 3b — one entry in Recents labelled with the target's name and icon, with the kit's screen inside it">
</div>

<div align="center">
<img src="assets/screens/04-a11y.png" width="46%" alt="Figure 4 — what an accessibility service reads from the login form">
</div>

**Every figure is a live capture**, taken on a real device against open-source
training apps: [OVAA](https://github.com/oversecured/ovaa),
[InsecureShop](https://github.com/hax0rgb/InsecureShop) and
[InsecureBankv2](https://github.com/dineshshetty/Android-InsecureBankv2). Nothing
is mocked up: the credentials in Figure 4 were typed on the device and read back
by the service. Figures 1, 2 and 4 are Android 17 (API 37); Figures 3 and 3b are
Android 8.0 (API 26), on an emulator, because that is a release where the task
hijack still merges. Figure 3 is the terminal that proves the task merge; Figure
3b is what the user actually sees — the Recents card carrying the target's name
and icon with the kit's screen inside it.

The Android release matters for what each vector can prove, and the overhead
table below says exactly where the platform helps the target and where it does
not.

> **Authorised testing only.** Use it on devices you control and on apps you
> have written permission to test. Every vector here is an attack that a real
> adversary uses; running them against an app you do not own may be a crime.

## Vectors

Four attacks, one screen each. The first three take the target from the list on
the phone. The fourth is the odd one out and I explain why below the table.

| Vector | What it answers | Target picked |
|---|---|---|
| **Overlay / tapjacking** | Does the app use `HIDE_OVERLAY_WINDOWS`, or filter obscured touches? If neither, a tap the user aimed at one screen lands on the app underneath. | on the phone |
| **Tap trap** | Does the app act on a tap that arrives during a transition, while the previous screen is still on top and swallowing input? | on the phone |
| **Accessibility** | Does the app mark credential fields with `android:accessibilityDataSensitive` and keep them out of the tree? If not, any enabled accessibility service can read them. | on the phone |
| **Task hijack** | Does the app's declared affinity leave it open to a StrandHogg-style task merge? On Android 11 and up the platform stops the merge for you; below that, an activity with the same affinity can land inside the target's task and appear under its identity in Recents. | compiled in |

**Why task hijack needs its own build.** `taskAffinity` is a manifest attribute,
so Android reads it when the APK is installed and never again. There is no API to
change it at runtime. The first three vectors work on any target you pick; the
fourth has to be compiled for the target you are testing —
`./build.ps1 -Target <package>` — and installed before it proves anything.

**What the task hijack actually does, and where it stops.** This is the vector
where the platform changed the most, so it is worth being precise about which
Android version you are on — and worth measuring rather than trusting the
version number, because the boundary is not where you would guess.

On Android 5.0 through 10 (API 21–29), the affinity is a plain string and nothing
else. When the kit's activity is launched while the target's task already exists,
the system puts it **inside that task**: one `TaskRecord` whose affinity is the
target's, with the target's own activity underneath and the kit on top. Recents
then draws a single card labelled with the target's name and icon, and what a
user sees when they tap it is the kit. That is the classic StrandHogg, and
`assets/screens/03-hijack.png` is the real terminal session showing it on
Android 8.0 — same `TaskRecord{… #16 A=oversecured.ovaa}`, `Hist #0` the target's
`LoginActivity`, `Hist #1` the kit.

Android 10 (API 29) behaves the same way: verified on a physical Android 10
handset with the same APK, one `TaskRecord{… A=oversecured.ovaa sz=2}`, the kit at
`Hist #1`, and the affinity still without a UID prefix. **Android 11 (API 30) is
where it stops.** On API 30 the same run leaves two tasks, and the affinity now
carries the owner's UID — `A=10167:<target>` for the target,
`A=10168:<target>` for the kit — so the names match but the tasks never merge.
Launch order makes no difference in either direction. By Android 17 nothing else
changed except the numbers.

That is the whole boundary: Android 10 and below merge, Android 11 and up do not.
Confirmed by running the same APK on API 26, API 29, API 30 and API 37.

## Android versions

**`minSdkVersion 21`, `targetSdkVersion 34` — runs from Android 5.0 (API 21) to Android 17 (API 37).** The
compatibility work is in the code, not just the manifest:

| API level | Handling |
|---|---|
| `TYPE_APPLICATION_OVERLAY` (26+) | falls back to `TYPE_PHONE` below 26 |
| `AccessibilityNodeInfo.getHintText()` (26+) | guarded — returns `null` below 26 |
| `QUERY_ALL_PACKAGES` (30+) | below 30 the package list is complete without it |


## What each vector actually proves

Measured, not assumed — on API 37 for the first three rows, and on API 26, 29, 30
and 37 for the task hijack, because the boundary is the whole answer there. The
point of this table is that an Android release can help the target as much as it
helps the tool, so a result is only a finding when the row says so.

| Vector | Result | What it means for a finding |
|---|---|---|
| Overlay / tapjacking | Works on API 37. The layer draws over the target and the tap reaches the app underneath. | A finding when the target neither hides overlays nor filters obscured touches. |
| Tap trap | Works on API 37. The target loads behind a six-second curtain that keeps absorbing input. | A finding when a sensitive action fires during the transition. |
| Accessibility | Works on API 37. The service reads everything on screen, including the email field in clear text. | The platform masks `isPassword` fields by default. If the app itself offers "show password", the mask drops and the password is readable — that is the app's defect, not the platform's. |
| Task hijack | Works on API 26 and API 29: the kit's activity merges into the target's own task. From API 30 it does not — the affinity gets a UID prefix and the kit keeps its own task. | On Android 5 to 10 that is the full StrandHogg and a real finding. On Android 11 and up it is enough to mislead a user reading Recents, not the classic attack. |

Two consequences worth stating plainly. First, none of the four is a "falso
negativo" of the tool: each row records what was measured, and a target that
defends itself produces a negative result that the tool reports as such. Second,
the accessibility result depends on the app under test, not on Android: the same
service on two different training apps read the password on one and only the
masked dots on the other.

## Known limitations

These are the places the tool will waste your afternoon if nobody tells you:

- **Overlay needs the permission granted.** `SYSTEM_ALERT_WINDOW` is not
  grantable at install. Grant it in *Settings → Apps → Special access → Display
  over other apps*, or with `adb shell appops set dev.tapkit
  SYSTEM_ALERT_WINDOW allow`. Without it the layer silently does not appear —
  the log line `addView failed` is the tell.
- **Modern targets may simply win.** An app on Android 12+ that calls
  `setHideOverlayWindows(true)` will not show the overlay at all. That is not a
  failure of the kit — it is the result you are there to record.
- **Tap trap is timing-dependent.** The transition window is short and the
  vector is the least deterministic of the four. Treat a negative as "not
  reproduced in this run", not as "protected".
- **Task hijack is version-gated, and that is the whole point.** The merge happens
  on Android 10 and below, and stops at Android 11, where the affinity gets a UID
  prefix and the kit keeps its own task. That is the platform, not the target.
- **Accessibility requires a manual toggle** in Settings and is visible to the
  user — the service shows up in the accessibility list while enabled.
- **The kit does not bypass root or RASP detection.** It is a UI-surface tool;
  it does not hide itself, and an app that enumerates installed packages or
  refuses to run on a rooted device may notice it.


## Why this shape, and not the obvious one

The usual way to test these vectors is a throwaway app per engagement: hard-code
the target package, rebuild, install, repeat for the next client. It works, but
the package name ends up baked into the artefact, the build has to travel with
whoever is testing, and you write the same app again every time.

TAP KIT flips that around. One binary, and the target is chosen on the phone.
The only thing that cannot work that way is `taskAffinity`, and that is the one
vector that stays a build parameter.

The other option is scripting everything over `adb`. That avoids installing an
app, but then the overlay is not a real window owned by a real app, and what you
demonstrate is weaker than what a malicious app could actually do. Keeping it as
an installed app is the point.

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
