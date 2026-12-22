# Security Policy

## What this repository is

TAP KIT is an attack tool, published so that testers can reproduce four Android
UI-surface attacks (tapjacking, tap trap, accessibility tree reading, task
hijack). It is meant to be used against training apps and against apps you are
authorised to test. Reporting a vulnerability that TAP KIT *finds* in another
app is not what this policy is for — report that to that app's owner.

## Reporting a problem in TAP KIT itself

If you find a security problem in the kit — something that could leak data it
should not touch, a build artefact that contains a key, a vector that affects
devices outside its target — report it privately:

**https://github.com/script-or-script/tapkit/security/advisories/new**

Please include the version (`adb shell dumpsys package dev.tapkit | grep
versionName`), the Android build, and the steps. Do not open a public issue
for it first.

## Signing key

The signing key is **not** in this repository and never was. `*.jks`,
`*.keystore` and `*.p12` are in `.gitignore`; the build takes the key from
`TAPKIT_KEYSTORE` outside the tree and falls back to an unsigned APK when it is
absent. See [docs/BUILD.md](../docs/BUILD.md#signing).

## Supported versions

Only the latest release receives fixes.
