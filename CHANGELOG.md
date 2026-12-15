# Changelog

## 1.0.0

First public release.

- Manager lists installed packages and stores the target on the device; for
  the overlay, tap trap and accessibility vectors no target package is
  embedded in the APK.
- Four vectors: overlay (tapjacking), tap trap, accessibility tree reader and
  task-affinity hijack (StrandHogg). The hijack is built per target
  (`./build.ps1 -Target <package>`) and carries that package as its
  `taskAffinity`.
- Task hijack merges into the target's task on Android 10 and below and stops
  at Android 11, where the affinity gets a UID prefix. Measured with the same
  APK on API 26, 29, 30 and 37.
- The accessibility service reads password fields in clear text: an
  `isPassword` field is not hidden from `AccessibilityNodeInfo.getText()`.
  `android:accessibilityDataSensitive` (API 34+) gates interaction to
  services declaring `isAccessibilityTool`; it does not remove the text.
- Runs from Android 5.0 (API 21) to Android 17 (API 37), with API guards for
  `TYPE_APPLICATION_OVERLAY` and `getHintText()`.
- Build without Gradle: `javac`, `d8`, `aapt2`, `zipalign`, `apksigner`.
- Signing key kept outside the repository; the build falls back to unsigned
  when no key is present.
