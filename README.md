<div align="center">

<img src="assets/banner.png" alt="TAP KIT — Android UI surface testing kit" width="100%">

**Android UI surface testing kit**

[![Latest release](https://img.shields.io/github/v/release/script-or-script/tapkit)](../../releases/latest)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![minSdk](https://img.shields.io/badge/minSdk-21%20(Android%205.0)-green.svg)](#android-versions)
[![Android 5.0–17](https://img.shields.io/badge/tested-API%2026%20%C2%B7%2029%20%C2%B7%2030%20%C2%B7%2037-orange.svg)](CHANGELOG.md)

</div>

**A word on use.** TAP KIT is an attack tool. Run it only on devices you own or
on apps you have written permission to test — see [Authorised testing
only](#authorised-testing-only).

---

## What it is

TAP KIT is one Android app that attacks the **UI surface** of any other app on
the same phone. For three of the four vectors you pick the target from a list on
the device and the kit reads that choice at run time; no target package appears
in the APK. The fourth, task hijack, is the exception: `taskAffinity` is a
manifest attribute, so that APK is compiled for a specific target and does carry
its package name. The README is explicit about it further down.

I wrote it because proving these findings by hand is tedious. You end up
rebuilding a throwaway app for every engagement just to put a fake login screen
over the target, and then you have to throw it away. TAP KIT does the same thing
with one install, and the target can be changed on the device — no rebuild for
the first three vectors.

<div align="center">
<a id="ui-1"></a>
<img src="assets/screens/ui-1-manager.png" width="46%" alt="UI 1 — the manager: TAP mark, the chosen target, the four vector cards and the app list">
<a id="ui-2"></a>
<img src="assets/screens/ui-2-filter.png" width="46%" alt="UI 2 — the manager filtered by name, the chosen app still marked with the target glyph">
</div>

**The app itself.** The manager ([UI 1](#ui-1)) is the first screen: the TAP
mark, the target currently selected, four vector cards in a 2×2 grid and the
app list with initial tiles and a filter ([UI 2](#ui-2)). The figures that
follow are the four vectors in action; the other screens of the app — the
control screens and the dialogs — are in [Interface](#interface) at the end.

<div align="center">
<a id="fig-1"></a>
<img src="assets/screens/01-overlay.png" width="46%" alt="Figure 1 — overlay card drawn over the target app">
<a id="fig-2"></a>
<img src="assets/screens/02-taptrap.png" width="46%" alt="Figure 2 — screen hold during the transition">
</div>

<div align="center">
<a id="fig-3"></a>
<img src="assets/screens/03-hijack.png" width="58%" alt="Figure 3 — the target's own card in Recents, asking for a password">
</div>

<div align="center">
<a id="fig-4"></a>
<img src="assets/screens/04-hijack-task.png" width="100%" alt="Figure 4 — one TaskRecord holding the target's login and the kit's activity">
</div>

<div align="center">
<a id="fig-5"></a>
<img src="assets/screens/05-a11y.png" width="46%" alt="Figure 5 — what an accessibility service reads from the login form">
</div>

**Every figure is a live capture.** Nothing is mocked up. Each one is a
screenshot of a real run, and each carries its own caption inside the image.

| Figure | What you are looking at | The attack | Android |
|---|---|---|---|
| **1** | A "Session expired" card covering the real app. The ring marks where the tap was aimed. | Overlay / tapjacking | 10 (API 29), also 17 (API 37) |
| **2** | A "Connecting" curtain while the next screen loads. | Tap trap | 10 (API 29), also 17 (API 37) |
| **3** | The phone's Recents list: one entry, with the target's name and icon, holding a fake login form. | Task hijack | 10 (API 29) |
| **4** | The terminal on the same device, showing the single task that makes Figure 3 possible. | Task hijack (evidence) | 10 (API 29) |
| **5** | A real login form. The dots are what the screen shows; the panel underneath is what the service reads. | Accessibility | 10 (API 29), also 17 (API 37) |

The five PoC figures were captured on one Android device running Android 10
(API 29). Figures 1 to 4 use [OVAA](https://github.com/oversecured/ovaa) as the
target; Figure 5 uses [InsecureShop](https://github.com/hax0rgb/InsecureShop),
whose login form is what the service reads. The overlay, tap trap and
accessibility vectors — the first three above — also work on Android 17
(API 37), the current release, as measured there. Task hijack is the exception:
Android 10 is the last release on which it still merges — on Android 11 and up
the same run leaves two tasks, as the measured table below states.

The Android release matters for what each vector can prove. The measured
results table further down says exactly where the platform helps the target and
where it does not.

<a id="authorised-testing-only"></a>

> **Authorised testing only.** Use it on devices you control and on apps you
> have written permission to test. Every vector here is an attack that a real
> adversary uses; running them against an app you do not own may be a crime.

## Vectors

Four attacks. The first three take the target from the list on the phone and run
from the manager. The fourth is the odd one out — it needs its own build, has a
control page and a bait page, and I explain why below the table.

| Vector | In plain words | What it answers | Figure | Target picked |
|---|---|---|---|---|
| **Overlay / tapjacking** | A fake login screen is drawn on top of the real app. The user taps the fake "SIGN IN" and the touch actually lands on the real app underneath. | Does the app use `HIDE_OVERLAY_WINDOWS`, or filter obscured touches? If neither, a tap the user aimed at one screen lands on the app underneath. | [Figure 1](#fig-1) | on the phone |
| **Tap trap** | The screen is covered for a moment while the next screen loads. A tap made in that gap hits the previous screen, not the one the user was looking at. | Does the app act on a tap that arrives during a transition, while the previous screen is still the one receiving it? | [Figure 2](#fig-2) | on the phone |
| **Accessibility** | An accessibility service reads the screen out loud for blind users. It also reads password fields — the app cannot tell the difference. | Does the app mark credential fields with `android:accessibilityDataSensitive`? If not, any enabled accessibility service can read them. | [Figure 5](#fig-5) | on the phone |
| **Task hijack** | The kit slips into the target's own task, so the phone's Recents list shows one entry with the target's name and icon — and the screen inside it belongs to the attacker. | Does the app's declared affinity leave it open to a StrandHogg-style task merge? On Android 11 and up the platform stops the merge for you; below that, an activity with the same affinity can land inside the target's task and appear under its identity in Recents. | [Figure 3](#fig-3) and [Figure 4](#fig-4) | compiled in |

Figure 4 is the terminal behind Figure 3: it shows the single task holding both
apps, which is what makes the fake Recents card possible.

**Why task hijack needs its own build.** `taskAffinity` is a manifest attribute,
so the system fixes it at install and there is no public API to change it at run
time. The first three vectors work on any target you pick; the fourth has to be
compiled for the target you are testing — `./build.ps1 -Target <package>` — and
installed before it proves anything.

**What the task hijack actually does, and where it stops.** This is the vector
where the platform changed the most, so it is worth being precise about which
Android version you are on — and worth measuring rather than trusting the
version number, because the boundary is not where you would guess.

Under Android 11, the affinity is a plain string. When the kit's activity is
launched while the target's task already exists, the system puts it **inside that
task**: one `TaskRecord` whose affinity is the target's, with the target's own
activity underneath and the kit on top. Recents then draws a single card labelled
with the target's name and icon, and what a user sees when they tap it is the
kit. That is the classic StrandHogg. Figure 3 is that card on Android 10 and
Figure 4 is the terminal proving the single task behind it — the task holds
both activities until the target process is killed, and afterwards the kit
alone under the target's affinity.

The merge was measured on **API 26 and API 29**, on two different devices with the
same APK. Below that it is described from the platform's documented behaviour, not
from a run here — API 21 to 25 was not exercised. **Android 11 (API 30) is where
it stops.** On API 30 the same run leaves two tasks, and the affinity now carries
the owner's UID — `A=10167:<target>` for the target, `A=10168:<target>` for the
kit — so the names match but the tasks never merge. Launch order makes no
difference on API 30 or API 37: two tasks in either direction.

That is the boundary as measured: Android 10 and below merge, Android 11 and up do
not. Confirmed with the same APK on API 26, 29, 30 and 37.

## Android versions

**`minSdkVersion 21`, `targetSdkVersion 34` — runs from Android 5.0 (API 21) to Android 17 (API 37).** The
compatibility work is in the code, not just the manifest:

| API level | Handling |
|---|---|
| `TYPE_APPLICATION_OVERLAY` (26+) | falls back to `TYPE_PHONE` below 26 |
| `AccessibilityNodeInfo.getHintText()` (26+) | guarded — returns `null` below 26 |
| `QUERY_ALL_PACKAGES` (30+) | declared unconditionally in the manifest; ignored below 30, where the package list is complete anyway |


## What each vector actually proves

Measured, not assumed — on API 29 (the figures) and on API 37 (Android 17) for
the first three rows, and on API 26, 29, 30 and 37 for the task hijack, because
the boundary is the whole answer there. The
point of this table is that an Android release can help the target as much as it
helps the tool, so a result is only a finding when the row says so.

| Vector | Figure | Result | What it means for a finding |
|---|---|---|---|
| Overlay / tapjacking | [1](#fig-1) | Works on API 29 and on API 37: the layer draws over the target and the tap reaches the app underneath. | A finding when the target neither hides overlays nor filters obscured touches. |
| Tap trap | [2](#fig-2) | Works on API 29 and on API 37: a curtain covers the screen for 6.6 s while the target loads; the tap lands on the window underneath, not on the curtain. | A finding when a sensitive action fires during the transition. |
| Accessibility | [5](#fig-5) | Works on API 29 and on API 37: the service reads text from up to 60 nodes of the active window, including a password field's contents in clear text. | An `isPassword` field is **not** hidden from an accessibility service: `AccessibilityNodeInfo.getText()` returns the password itself. From API 34 an app can set `android:accessibilityDataSensitive="yes"` on a view to restrict *interaction* to services that declare `isAccessibilityTool` — it gates interaction, it does not remove the text. TAP KIT does not declare that flag, so on such an app the text may still be readable; record which case you hit. |
| Task hijack | [3](#fig-3), [4](#fig-4) | Works on API 26 and API 29: the kit's activity merges into the target's own task. From API 30 it does not — the affinity gets a UID prefix and the kit keeps its own task. | On Android 10 and below that is the full StrandHogg and a real finding (measured on API 26 and 29). On Android 11 and up it is enough to mislead a user reading Recents, not the classic attack. |

Two consequences worth stating plainly. First, none of the four is a false
negative of the tool: each row records what was measured, and a target that
defends itself produces a negative result that the tool reports as such. Second,
the accessibility result depends on the app under test, not on Android: a field
marked `accessibilityDataSensitive` restricts interaction to services declaring
`isAccessibilityTool`, and a field that is not marked gives its contents away —
the password in Figure 5 came from a form that does not mark it.

## Known limitations

These are the places the tool will waste your afternoon if nobody tells you:

- **Overlay needs the permission granted.** `SYSTEM_ALERT_WINDOW` is not
  grantable at install. Grant it in *Settings → Apps → Special access → Display
  over other apps*, or with `adb shell appops set dev.tapkit
  SYSTEM_ALERT_WINDOW allow`. Without it the layer silently does not appear —
  the log line `addView failed` is the tell. The accessibility panel and the
  tap-trap curtain need the same permission and log their own failure
  (`could not show the panel`, `could not place the hold window`).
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

Then: pick a target, choose a vector. The manager reads the target and the three
run-at-runtime vectors use it; the accessibility panel also needs
`SYSTEM_ALERT_WINDOW`, since it is drawn over the target.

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
2. Grant `SYSTEM_ALERT_WINDOW` too — the service draws its panel over the target.
3. Open the target app.
4. Read what the tree exposes, on screen in the panel and in the log:

```bash
adb logcat -s POC-A11Y
```

### Task hijack

```bash
./build.ps1 -Target <target.package>
adb install -r -d out/tapkit-hijack.apk
# open the target once, so its task exists, then launch the kit into it
adb shell am start -n dev.tapkit/.HijackActivity --ez isca true
adb shell dumpsys activity activities | grep -A2 <target.package>
adb logcat -s POC-HIJACK
```

## Build

Only needed if you change the code, or to build the task-hijack APK for a
target (that one always needs a build). No Gradle: `javac` + `d8` + `aapt2` +
`zipalign` + `apksigner`.

```powershell
./build.ps1
# out/tapkit.apk           — manager, covers overlay / trap / accessibility
```

```powershell
./build.ps1 -Target com.example.app
# out/tapkit-hijack.apk    — with that target's taskAffinity
```

Requirements: a JDK 17+ (`JAVA_HOME` or `javac` on `PATH`), and an Android SDK
with build-tools and a platform. The script picks the highest installed version
of each, so no path needs editing. See [docs/BUILD.md](docs/BUILD.md) for the
signing key, the environment traps and how to reproduce a release.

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
    Ui.java                    theme and widgets (cards, buttons, dialogs)
    Glyph.java                 vector icons drawn on a 24-unit canvas
build.ps1
docs/BUILD.md
```

## Interface

The manager and the vector screens share one theme (`Ui.java`): a near-black
background, layered surface cards with a thin stroke, orange as the accent and
white for the primary button — the same pair as the icon. Icons are drawn in
`Glyph.java` on a 24-unit canvas (no assets, no AndroidX): two stacked layers
for the overlay, an hourglass for the screen hold, an eye for the accessibility
reader, a task card for the hijack, a target for the chosen app.

The manager is [UI 1](#ui-1): a header with the TAP mark, a target card, four
vector cards in a 2×2 grid, and the app list with initial tiles and a debounced
filter ([UI 2](#ui-2)). The overlay, screen-hold and task-hijack control screens
([UI 3](#ui-3), [UI 4](#ui-4), [UI 5](#ui-5)) use the same top bar, card and
buttons; the accessibility instructions and the hijack build command open in a
centred dialog ([UI 6](#ui-6), [UI 7](#ui-7)).

| Figure | Screen |
|---|---|
| [UI 1](#ui-1) | Manager — TAP mark, chosen target, four vector cards (2×2), app list |
| [UI 2](#ui-2) | Manager, filtered by `shop`; the chosen app stays marked with the target glyph |
| [UI 3](#ui-3) | Overlay control — target card, *Launch target and apply layer*, *Remove layer* |
| [UI 4](#ui-4) | Screen hold control — target card, *Launch with hold*, *Stop* |
| [UI 5](#ui-5) | Task hijack control — affinity baked into this build, the relaunch command |
| [UI 6](#ui-6) | Manager dialog — build command for the target (task hijack) |
| [UI 7](#ui-7) | Manager dialog — accessibility steps and `adb logcat -s POC-A11Y` |

All seven were captured on the same Android 10 (API 29) device as the
PoC figures, with the target set to InsecureShop. The readers that sit over the
target — the overlay card ([Figure 1](#fig-1)) and the accessibility panel
([Figure 5](#fig-5)) — keep their own look on purpose: they are the bait the
target user sees, not the kit's chrome.

<div align="center">
<a id="ui-3"></a>
<img src="assets/screens/ui-3-overlay.png" width="46%" alt="UI 3 — overlay control screen">
<a id="ui-4"></a>
<img src="assets/screens/ui-4-trap.png" width="46%" alt="UI 4 — screen hold control screen">
</div>

<div align="center">
<a id="ui-5"></a>
<img src="assets/screens/ui-5-hijack.png" width="46%" alt="UI 5 — task hijack control screen">
</div>

<div align="center">
<a id="ui-6"></a>
<img src="assets/screens/ui-6-dialog-hijack.png" width="46%" alt="UI 6 — manager dialog with the hijack build command">
<a id="ui-7"></a>
<img src="assets/screens/ui-7-dialog-a11y.png" width="46%" alt="UI 7 — manager dialog with the accessibility steps">
</div>

## License

MIT — see [LICENSE](LICENSE).
