# Changelog

## 1.0.1

- Task hijack documented as what it actually is, per Android version. Measured
  with the same APK on API 26, 29, 30 and 37: the merge happens on Android 10 and
  below and stops at Android 11, where the affinity gets a UID prefix. The README
  said "partial" everywhere, which understated the vector on old builds and
  overstated it on new ones.
- Figure 3 recaptured on Android 8.0 (API 26) in a real terminal session, showing
  a single `TaskRecord` with the kit stacked inside the target's task. The old
  figure came from API 37 and showed the opposite.
- Figure 3b added: the same run seen from the user's side, in Recents. One card,
  labelled with the target's own name and icon, holding the kit's screen — the
  thing the terminal only implies.
- Figure 4 no longer cuts the panel footer: the legend separator sat 112 px above
  the last line and sliced "6 nodes · 4 readable · 2 fields" in half.
- `docs/BUILD.md`: how to run the hijack test on an emulator, including the
  `ANDROID_SDK_ROOT` trap that stops the AVD from booting.

## 1.0.0

First public release.

- Manager lists installed packages and stores the target on the device; no
  package name is embedded in the APK or in the manifest except the kit's own.
- Four vectors: overlay (tapjacking), tap trap, accessibility tree reader and
  task-affinity hijack.
- Runs from Android 5.0 (API 21) to Android 16+, with API guards for
  `TYPE_APPLICATION_OVERLAY`, `getHintText()` and `QUERY_ALL_PACKAGES`.
- Build without Gradle: `javac`, `d8`, `aapt2`, `zipalign`, `apksigner`.
- Signing key kept outside the repository; the build falls back to unsigned
  when no key is present.
