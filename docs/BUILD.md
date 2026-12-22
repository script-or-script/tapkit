# Build

No Gradle. `javac` + `d8` + `aapt2` + `zipalign` + `apksigner`, all from the
Android SDK.

## Requirements

- JDK 17 or newer (`JAVA_HOME`, `javac` on `PATH`, or a JDK under
  `C:\Program Files\Java`)
- Android SDK with `build-tools` and a platform. The script takes the highest
  installed version of each, so it is not pinned to a release.
- `adb` with an authorised device, for install

`build.ps1` looks for the SDK at `$env:ANDROID_SDK_ROOT`, falling back to
`%LOCALAPPDATA%\Android\Sdk`.

## The two outputs

```powershell
./build.ps1
# out/tapkit.apk  — manager. Overlay, tap trap and accessibility all resolve
#                   the target at runtime, so this one APK covers them.
```

```powershell
./build.ps1 -Target com.example.app
# out/tapkit-hijack.apk — the same app with that package's taskAffinity baked
#                         into the manifest.
```

Without `-Target` the affinity falls back to `dev.tapkit`, i.e. the kit's own
package. That is deliberate: a "hijack" build pointing at itself would produce
a byte-identical APK and demonstrate nothing, so do not ship one.

## Signing

**The signing key lives outside the repository.** Keep it out of any folder that
might get zipped or shared, and back it up separately from the code.

```
TAPKIT_KEYSTORE   path to the .jks
TAPKIT_KS_PASS    keystore password
TAPKIT_KEY_PASS   key password
```

```powershell
$env:TAPKIT_KEYSTORE = "C:\keys\tapkit-release.jks"
$env:TAPKIT_KS_PASS  = "..."
$env:TAPKIT_KEY_PASS = "..."
./build.ps1
```

With no key present the build still succeeds and produces an **unsigned** APK,
with a warning. That is so a clean clone builds; it is not distributable.

`*.jks`, `*.keystore` and `*.p12` are in `.gitignore`.

## Environment traps

Each of these cost a build cycle and is not obvious from the error message.

**`%` in the working path breaks `d8.bat` and `apksigner.bat`.**
They are `.bat` files, and `cmd.exe` expands `%VAR%` before the JVM sees the
argument. A folder named `26-0001%20Project` reaches `d8` as
`26-00010Project`, and it fails with `NoSuchFileException` on a file that
plainly exists. `build.ps1` therefore does all its work in a temp directory
with no `%` in the path and copies the APK back.

**`aapt2` rejects a manifest with a BOM.** Writing the manifest with
PowerShell's default `Set-Content -Encoding utf8` inserts a BOM before `<?xml`,
and `aapt2` reports `not well-formed (invalid token)` on a line that looks
fine. The script writes with `UTF8Encoding($false)`.

**`--` inside an XML comment is invalid XML.** A comment containing
`(--target)` fails to parse. Reword it.

**`-bootclasspath` is not allowed with `--release`.** Use
`javac --release 17 -classpath <android.jar>`; `-source 17 -target 17` with
`-bootclasspath` is refused outright.

**`R.java` only exists after `aapt2 link`.** `aapt2 link --java` generates it,
and it has to be passed to `javac` along with the sources, or any reference to
`R.anim`, `R.xml` or `R.mipmap` fails to compile.

**`d8` needs an existing output directory.** `--output` pointing at a path that
does not exist fails with a confusing "Invalid output" message.

## Testing the task hijack needs an old emulator

The hijack only merges on Android 10 and below, so a modern phone cannot show it.
An AVD is the cheapest way to have one — but a system image is 3 GB and an
instance grows to 2.6 GB, so put both on a roomy disk if the system drive is
tight.

```powershell
$sdk  = "D:\Android\Sdk"
$avd  = "D:\Android\avd"
New-Item -ItemType Directory -Force $sdk, $avd | Out-Null

& "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat" `
    --sdk_root=$sdk "system-images;android-26;google_apis;x86_64"

$env:ANDROID_SDK_ROOT = $sdk
$env:ANDROID_AVD_HOME  = $avd
& "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\avdmanager.bat" `
    create avd -n tapkit_api26 -k "system-images;android-26;google_apis;x86_64" -d medium_phone

& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" `
    -avd tapkit_api26 -no-snapshot -no-audio -gpu swiftshader_indirect
```

`--sdk_root` puts the image where you want it; `ANDROID_AVD_HOME` puts the
instance there too, and is read by both `avdmanager` and the emulator. Without
`--sdk_root` the image lands under `%LOCALAPPDATA%` on C:, which is the usual
reason a machine runs out of space mid-test.

**Set `ANDROID_SDK_ROOT` before starting the emulator.** Without it the launcher
looks for system images under whichever SDK path it guesses — often the scoop
shim under `%USERPROFILE%\scoop\apps\android-clt\current`, which has none — and
dies with `FATAL | Cannot find AVD system path`. The image you just downloaded
sits under `%LOCALAPPDATA%\Android\Sdk`, so point the variable there.

Then prove it. The order matters: the target task has to exist before the kit
joins it.

```bash
# 1. open the target once, so its task exists
adb shell monkey -p <target> -c android.intent.category.LAUNCHER 1
# 2. launch the kit into that task and show the bait screen
adb shell am start -n dev.tapkit/.HijackActivity --ez isca true
# 3. check
adb shell dumpsys activity activities | grep -E "TaskRecord|Hist #"
```

You are looking for **one** `TaskRecord` whose `A=` is the target, with the
target's activity at `Hist #0` and `dev.tapkit/.HijackActivity` at `Hist #1`.
On API 30 and above you will see two separate tasks instead, each `sz=1`, and that
is the platform, not a build problem — the merge stops at Android 11.

The `--ez isca true` extra is the same thing the "Show the bait screen" button
does; the activity opens its bait UI instead of its control page. Press Home and
open Recents to see the card the user would see.

To show that the target app itself is not running behind the card, root the
emulator (or a rooted device) and kill the process without touching the task:

```bash
adb shell 'su -c "kill -9 $(pidof <target>)"'
adb shell 'ps | grep <target>; echo fim'    # only "fim"
```

`am force-stop` is not usable here: it also removes the target task, which is
the evidence. After the kill, `dumpsys activity activities` shows the same
`TaskRecord` with the target's affinity and `sz=1`: the target's own history
entry is gone and `dev.tapkit/.HijackActivity` is the only one left in it.
Capture the `dumpsys` that way and the Recents card together — Figure 3 and
Figure 4 in the README.

## The two APKs share one package

The hijack build has the same package name (`dev.tapkit`) and the same signing
key as the base APK, so installing one **replaces** the other. After running
`adb install -r -d out/tapkit-hijack.apk` the device only has the hijack APK
until the base one is installed again:

```powershell
./build.ps1 -Target <package>
adb install -r -d out/tapkit-hijack.apk     # replaces the base APK
# ... test task hijack ...
./build.ps1
adb install -r out/tapkit.apk               # back to the base APK
```

A symptom worth knowing: with the base APK installed, `HijackActivity` runs in
its own task (`A=dev.tapkit`), because the affinity baked into the manifest is
the kit's own package. Nothing is wrong with the run — the build parameter was
simply not in the installed APK.

## Verifying a build

```bash
aapt2 dump badging out/tapkit.apk | grep -E "^package:|minSdk|application-label"
apksigner verify --print-certs out/tapkit.apk
```

Expect `package: name='dev.tapkit'`, `minSdkVersion:'21'` and the release
certificate.
