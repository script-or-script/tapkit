# Changelog

## 1.0.0

First public release.

- Manager lists installed packages (filter by name or package, debounced) and
  stores the target on the device; for the overlay, tap trap and accessibility
  vectors no target package is embedded in the APK.
- Four vectors: overlay (tapjacking), tap trap, accessibility tree reader and
  task-affinity hijack (StrandHogg). The hijack is built per target
  (`./build.ps1 -Target <package>`) and carries that package as its
  `taskAffinity`; both APKs share the package and the key, so installing one
  replaces the other.
- Task hijack merges into the target's task on Android 10 and below and stops
  at Android 11, where the affinity gets a UID prefix. Measured with the same
  APK on API 26, 29, 30 and 37.
- The accessibility service reads password fields in clear text: an
  `isPassword` field is not hidden from `AccessibilityNodeInfo.getText()`.
  `android:accessibilityDataSensitive` (API 34+) gates interaction to
  services declaring `isAccessibilityTool`; it does not remove the text.
- Overlay: the pulse ring is anchored on the fake SIGN IN button after layout,
  so it lines up on any screen aspect. Accessibility panel: compact rows and a
  lower height cap, so the target form stays visible above it on a 16:9 screen.
- Interface: one theme (`Ui.java`: near-black background, surface cards,
  orange accent, white primary button) and vector icons drawn on a 24-unit
  canvas (`Glyph.java`, no assets, no AndroidX). Manager with header, target
  card, four vector cards in a 2×2 grid and the app list; control screens with
  a top bar; accessibility instructions and the hijack build command in a
  centred dialog. The README shows the app itself — manager, filter, the three
  control screens and the two dialogs (UI 1–UI 7) — next to the PoC figures.
- Runs from Android 5.0 (API 21) and up, with API guards for
  `TYPE_APPLICATION_OVERLAY` and `getHintText()`. The overlay, tap trap and
  accessibility figures (Figures 1, 2 and 5) are Android 17 (API 37) captures;
  the task-hijack figures (Figures 3 and 4) and the interface screens
  (UI 1–UI 7) were captured on Android 10 (API 29). Task hijack is the
  exception: it merges on Android 10 and below only.
- Build without Gradle: `javac`, `d8`, `aapt2`, `zipalign`, `apksigner`.
- Signing key kept outside the repository; the build falls back to unsigned
  when no key is present.
