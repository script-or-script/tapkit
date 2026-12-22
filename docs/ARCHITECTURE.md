# Architecture

## One manager, four vectors

`ManagerActivity` lists every package with a launcher activity (filter by
name or package, debounced) and stores the choice in `SharedPreferences`
(`dev.tapkit` / `alvo_pkg`, plus the label for display). `OverlayActivity`,
`TrapActivity` and `A11yService` read that value at run time, so those three
need no target-specific build. `HijackActivity` is the exception and is
described below.

```
ManagerActivity  ──writes──▶  SharedPreferences
                                   │
          ┌────────────────────────┼────────────────────────┐
          ▼                        ▼                        ▼
   OverlayActivity          TrapActivity            A11yService
   (TYPE_*_OVERLAY,         (own overlay window     (filters events by
    FLAG_NOT_TOUCHABLE)      that fades over 6.6 s)  ev.getPackageName)
```

`HijackActivity` is the exception: `taskAffinity` is a manifest attribute, so
the hijack APK is built per target (`build.ps1 -Target <package>`) and does
carry that package name. At run time the activity reads its own affinity back
from `PackageManager` and uses it as the target package: it launches the target,
and the second launch of the kit lands inside the target task it just created.
Two manifest attributes do the work there — `taskAffinity` makes the task match,
and `allowTaskReparenting="true"` lets the activity follow the target into it.
The activity also sets `excludeFromRecents="true"`: the entry you see in Recents
is the target task, and the center of that card is this activity.

## Why each vector looks the way it does

**Overlay.** A real window, not a screenshot. `FLAG_NOT_TOUCHABLE` makes the
touch fall through to whatever is beneath — which is exactly the condition
`setFilterTouchesWhenObscured` exists to detect. `TYPE_APPLICATION_OVERLAY` is
API 26+; below that the code uses `TYPE_PHONE`, still accepted on those
versions.

**Tap trap.** A full-screen overlay window covers the screen for 6.6 s while the
target loads. The curtain itself is `FLAG_NOT_TOUCHABLE`, so it never absorbs a
tap: input falls to the window underneath, which is the previous surface of the
target still composed behind it. That is what the vector exercises — an action
that fires during the transition. The curtain has to be its own window, not a
view inside the kit's activity — the activity leaves the foreground the moment
the target launches, and a view would go with it.

**Accessibility.** A normal `AccessibilityService`, enabled by the user, that
walks the active window's tree and logs text, content descriptions, hints and
whether a node is editable or a password field. It only acts when the focused
package matches the chosen target, so the log is not polluted by system UI.

**Task hijack.** An activity whose `taskAffinity` equals the target's package
name enters the target's task stack and appears inside its visual context. The
affinity is a manifest attribute; there is no public API for it, which is why
this vector is a build parameter rather than a runtime choice. It merges on
Android 10 and below and stops merging on Android 11, where the affinity gains a
UID prefix — see the measured table in the README.

## Shared UI

`Ui.java` holds the theme and the widgets used by the kit's own screens: the
near-black background, surface cards, the orange accent, the white primary
button, the top bar with the back glyph, the centred dialog and the bottom
sheet. `Glyph.java` draws the icons on a 24-unit canvas with `Canvas` paths —
no image assets and no AndroidX. Both are plain classes compiled by the same
`javac` pass; `build.ps1` picks them up with the other sources.

Two surfaces sit over the target and keep their own drawing: the overlay card
and the accessibility panel. They are what the target user sees, so they
imitate the app under test, not the kit. The accessibility panel is drawn in a
`Canvas` view because an overlay window inherits the system alpha; `Ui` colours
are used there for the palette only.

## What it deliberately does not do

- No root requirement and no attempt to evade root or RASP detection.
- No hiding from the package manager — the kit is visible as an installed app,
  because a testing tool should be identifiable.
- No exfiltration, no network access, no persistence beyond the stored target.
