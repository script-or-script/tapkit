# Changelog

## 1.1.0

**The task hijack now shows something a person can read as an attack.**

- `HijackActivity` draws a real bait screen instead of a diagnostic page: a
  "Session expired" form with the target's own label at the top, read at run time
  from `PackageManager`. That is what the card in Recents shows now, so a capture
  of it needs no explanation. The activity opens on a control page first, unless
  it is started with `--ez isca true`, which is what the "Show the bait screen"
  button and the BUILD.md recipe use.
- The tool could not be checked end to end before: the manager printed a build
  command with a `-Variant` parameter that does not exist and an `out\pockit-hijack.apk`
  path that does not exist. Both corrected.
- `SharedPreferences` name fixed from `pockit` to `dev.tapkit`, matching the docs.
  The other components read the same file, so an install from an older build
  keeps its target only if it was written under the old name.
- Remaining Portuguese strings in the UI translated — the manager's filter hint
  and empty state, and the accessibility panel's field line, which now reads
  `field: editable=… password=…` like the rest of the panel.

Documentation corrections, several of them claims that were simply false:

- **Accessibility.** The README said the platform masks `isPassword` fields. It
  does not: `AccessibilityNodeInfo.getText()` returns the password, which is what
  Figure 5 shows. The text now describes `android:accessibilityDataSensitive`,
  which is the flag an app has to set to keep a field out of the tree.
- **"The target's package name is never written into the APK."** False for the
  task hijack, whose whole mechanism is a `taskAffinity` naming the target. The
  claim is now scoped to the three vectors that read the target at run time.
- **Task hijack boundary.** Measured on API 26, 29, 30 and 37 with the same APK:
  merges on Android 10 and below, stops at Android 11. The API 21–25 range is now
  stated as documented behaviour, not as a measurement.
- **Tap trap.** The curtain is `FLAG_NOT_TOUCHABLE` and never absorbs the tap; the
  window underneath does. It covers 6.6 s, not "six seconds".
- Figures renumbered to reading order, one file per number: 1 overlay, 2 tap trap,
  3 the hijacked Recents card, 4 the terminal proving the merge, 5 accessibility.
  Figure 5 no longer slices its own panel footer.
- `docs/ARCHITECTURE.md` now explains `allowTaskReparenting` and
  `excludeFromRecents`, which the vector depends on and the text never mentioned.
- `docs/BUILD.md` says how to put the emulator image and instance on another
  disk (`--sdk_root`, `ANDROID_AVD_HOME`); a full system drive is what stops the
  AVD from booting in the first place.

## 1.0.0

First public release.

- Manager lists installed packages and stores the target on the device; for the
  first three vectors no package name is embedded in the APK.
- Four vectors: overlay (tapjacking), tap trap, accessibility tree reader and
  task-affinity hijack.
- Runs from Android 5.0 (API 21) to Android 17 (API 37), with API guards for
  `TYPE_APPLICATION_OVERLAY` and `getHintText()`.
- Build without Gradle: `javac`, `d8`, `aapt2`, `zipalign`, `apksigner`.
- Signing key kept outside the repository; the build falls back to unsigned
  when no key is present.
