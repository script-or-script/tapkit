# Changelog

## 1.0.1

- Task hijack documented as what it actually is, per Android version. Measured:
  one merged task on Android 8.0 and on Android 10, two separate tasks on
  Android 17. The README said "partial" everywhere, which understated the vector
  on old builds and overstated it on new ones.
- Figure 3 recaptured on Android 8.0 (API 26) in a real terminal session, showing
  a single `TaskRecord` with the kit stacked inside the target's task. The old
  figure came from API 37 and showed the opposite.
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
