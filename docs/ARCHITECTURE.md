# Architecture

## One manager, four vectors

`ManagerActivity` lists every package with a launcher activity and stores the
choice in `SharedPreferences` (`dev.tapkit` / `alvo_pkg`). Every other component
reads that value at run time. Nothing in the APK names a target.

```
ManagerActivity  ──writes──▶  SharedPreferences
                                   │
          ┌────────────────────────┼────────────────────────┐
          ▼                        ▼                        ▼
   OverlayActivity          TrapActivity            A11yService
   (TYPE_*_OVERLAY,         (overridePending        (filters events by
    FLAG_NOT_TOUCHABLE)      Transition(hold))       ev.getPackageName)
```

`HijackActivity` is the exception: it reads its own `taskAffinity` from
`PackageManager` and reports it, because the affinity is fixed in the manifest.

## Why each vector looks the way it does

**Overlay.** A real window, not a screenshot. `FLAG_NOT_TOUCHABLE` makes the
touch fall through to whatever is beneath — which is exactly the condition
`setFilterTouchesWhenObscured` exists to detect. `TYPE_APPLICATION_OVERLAY` is
API 26+; below that the code uses `TYPE_PHONE`, still accepted on those
versions.

**Tap trap.** `overridePendingTransition` with a six-second hold animation. The
originating window stays composed during the animation and keeps receiving
input, so a tap aimed at the next screen lands on the previous one.

**Accessibility.** A normal `AccessibilityService`, enabled by the user, that
walks the active window's tree and logs text, content descriptions, hints and
whether a node is editable or a password field. It only acts when the focused
package matches the chosen target, so the log is not polluted by system UI.

**Task hijack.** An activity whose `taskAffinity` equals the target's package
name enters the target's task stack and appears inside its visual context. The
affinity is a manifest attribute; there is no runtime API for it, which is why
this vector is a build parameter rather than a runtime choice.

## What it deliberately does not do

- No root requirement and no attempt to evade root or RASP detection.
- No hiding from the package manager — the kit is visible as an installed app,
  because a testing tool should be identifiable.
- No exfiltration, no network access, no persistence beyond the stored target.
