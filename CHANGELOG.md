# Changelog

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
