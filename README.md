# DualOS 2.0.1 — Galaxy A53 5G Edition

**DualOS** runs full Android 16 QPR0 custom ROM GSIs (**LineageOS**, **Infinity-X** and **Evolution X**) next to stock **One UI 8** on a rooted **Samsung Galaxy A53 5G (SM-A536, Exynos 1280 / `s5e8825`)**. Nothing is flashed, and you return to One UI in place.

---

## Install

1. Download `DualOS-2.0.1.apk` from the [latest release](https://github.com/Polaricito/DualOS/releases/latest) and install it. The phone must be rooted (Magisk, KernelSU or APatch).
2. Open DualOS, grant root and pick a system. The app links to that system's image for your model and downloads the files the system needs.
3. Copy the image to the phone, run **Set up**, then **Start**.

Later versions install themselves from inside the app.

**Updating from a debug build or an older DualOS 2.0.x:** 2.0.1 is the first build signed with the DualOS release key. Uninstall the old app once before installing it. Systems you already set up stay on the phone; only the app's own data is lost.

## Downloads

| System | Version (description) | Image |
| :--- | :--- | :--- |
| **LineageOS** | LineageOS 23, the last release on Android 16 QPR0 | [`DualOS_LineageOS23_GalaxyA53.img.gz`](https://github.com/Polaricito/DualOS/releases/download/images-a536e/DualOS_LineageOS23_GalaxyA53.img.gz) |
| **Infinity-X** | Infinity-X 3.5, the last release on Android 16 QPR0 | [`DualOS_InfinityX35_GalaxyA53.img.gz`](https://github.com/Polaricito/DualOS/releases/download/images-a536e/DualOS_InfinityX35_GalaxyA53.img.gz) |
| **Evolution X** | Evolution X 11.1, the last release on Android 16 QPR0, with its own Google apps | [`DualOS_EvolutionX_GalaxyA53.img.gz`](https://github.com/Polaricito/DualOS/releases/download/images-a536e/DualOS_EvolutionX_GalaxyA53.img.gz) |

Each model gets its own image release (`images-<model>`, for now [`images-a536e`](https://github.com/Polaricito/DualOS/releases/tag/images-a536e)). The app checks each image's size and SHA-256 before using it. The files each system needs next to its image (patched framework, APEX payloads, overlays, Samsung Camera) are downloaded by the app from [DualOS-files](https://github.com/Polaricito/DualOS-files).

## Status per model

| Model | Status |
| :--- | :--- |
| **SM-A536E** | **Optimised**: LineageOS, Infinity-X and Evolution X have run full sessions on it |
| SM-A536B, U, N, W and other A53 5G variants | **Experimental**: firmware differs between variants; the app asks you to confirm before the first session |

## Reporting a problem

After a session, open **Diagnostics → Session logs** and tap **Report on GitHub**. The app saves the logs zip to Downloads and opens a [prefilled issue](https://github.com/Polaricito/DualOS/issues/new?template=session-logs.yml) with your model, firmware and system. Attach the zip to the issue before sending it. Logs are redacted before they are saved, but read them through first.

---

## What's New in DualOS 2.0.1

- **Evolution X 11.1** as a third system, with its own Google apps. It ships without Samsung Camera; Aperture gets only One UI's public camera IDs, so its lens list shows real lenses only.
- **Optimised per model**: all three systems are Optimised on the SM-A536E and Experimental on the other A53 5G models.
- **System names without versions**: the version is in each system's description.
- **DualOS's own downloads and log reports**: images from this repository's per-model releases, set files from DualOS-files, and session logs reported as GitHub issues.
- **Roblox and other AAudio games** no longer drop to 2 FPS (an AAudio MMAP stall), no more false update or restore prompts, and session times use wall-clock time.

## What's New in DualOS 2.0.0

- **Jetpack Compose + Material 3 Expressive Redesign**: Both the host app (`:app`, `com.dualos.a53`) and the in-guest companion app (`:guest`, labeled **DualOS** inside guest sessions) have been rebuilt from scratch in Jetpack Compose + Material 3 Expressive (`material3:1.5.0`, Dynamic Color, expressive motion & shapes, wavy progress indicators, segmented controls) with all Samsung SESL9 / OneUIProject dependencies removed.
- **Unified 3-Tab Hub**: Systems selector, readiness checks, Galaxy A53 guest capabilities, settings, and diagnostics/log tools organized cleanly into **Systems**, **Settings**, and **Diagnostics**.
- **Isolated Guest Lockscreen PIN / Password**: Guest lockscreen credentials are verified and stored strictly inside the guest stage (`OneOSGuestLock` in `services_patched.jar`), never touching One UI's Weaver, Gatekeeper, Keystore2, or `vold` keys.
- **Guest NFC (`ONEOS_GUEST_NFC=1|0`)**: Safe guest NFC staging with host vendor HAL restart handoff and symlink-safe first-boot preferences (no NFC factory reset).
- **Safe microSD Access (`ONEOS_GUEST_SDCARD=ro|rw|off`)**: Sanitizes guest fstab `voldmanaged=sdcard:*` entries so guest `vold` never touches raw block devices, and bind-mounts kernel-only SD filesystems into `/storage/emulated/0/ExternalSD` (enforcing read-only when One UI eCryptfs encryption is detected).
- **Smooth Kawase2 Window Blurs (`ONEOS_GUEST_BLUR=1|0`)**: Hardware-accelerated RenderEngine blurs on Mali-G68 with automatic thermal protection (`>= 44 °C` pause / `<= 41 °C` restore).
- **ART & SELinux Reliability Fixes**: Fixes ART `profman` / `odrefresh` boot compilation, repairs guest `plat_seapp_contexts` and `plat_mac_permissions.xml` for `NetworkStackGoogle`, and protects `/data/tombstones` while restoring SELinux Enforcing on return to One UI. *(Note: the kernel remains Permissive during active guest sessions and returns to Enforcing when going back to One UI.)*

---

## Supported Hardware & Systems

| Component | Supported Target |
| :--- | :--- |
| **Device** | Samsung Galaxy A53 5G (`SM-A536E` / `SM-A536B` / `SM-A536*`, `a53x`, Exynos 1280 `s5e8825`) |
| **Host OS** | One UI 8 (Android 16 QPR0, SDK 36, `BP2A.250805.005`) |
| **Root** | Magisk, KernelSU, or APatch |
| **Guest Systems** | **LineageOS 23** and **Infinity-X 3.5** (Android 16 QPR0 VANILLA EXT4 GSIs), **Evolution X 11.1** (Android 16 QPR0 GSI with GApps) |

Other Samsung devices are intentionally excluded from DualOS to keep patches, scripts, and APK assets tightly focused on the Galaxy A53 5G.

---

## Building Locally

### Prerequisites
- JDK 21 (`JAVA_HOME`)
- Android SDK with `platforms/android-37.0` and `build-tools/36.0.0`+ (`ANDROID_HOME`)
- Python 3 (for overlay verification & shell checks)

### 1. Build & Stage the Guest Companion App (`:guest`)
```bash
# Debug-signed local build (or pass `release` with ~/.oneos-release/keystore.properties)
scripts/build-guest-manager.sh --debug
```

### 2. Build Overlay Payloads (when updating framework/services patches)
```bash
# One set per image; Evolution X (no Samsung Camera) also needs ONEOS_HIDE_HIDDEN_CAMERA_IDS=1
scripts/make-overlays.sh <system.img> out/overlays_<set>_r1
```
Then update `app-android/packages/<set>.sha256` and `<set>.guards.txt` to the new files.

### 3. Run Unit Tests & Verification
```bash
cd app-android
./gradlew :core:model:test :core:safety:test :core:root:testDebugUnitTest
```

### 4. Build Host APKs (`:app`)
```bash
cd app-android

# DualOS Full (with locally built out/overlays_* packed into APK)
./gradlew :app:assembleFullDebug -Poneos.series=a53 -Poneos.packSets=true

# DualOS Probe (read-only diagnostics edition)
./gradlew :app:assembleProbeDebug
```

### 5. Release
Releases are signed with the DualOS release key (`CN=DualOS`, certificate SHA-256 `527bbd91…853d0a0b`), kept outside the repository in `~/.oneos-release/` (`dualos-release.jks` and `keystore.properties`). Every update must be signed with this same key; keep an offline copy. The release APK carries no set files: they are assets of a [DualOS-files](https://github.com/Polaricito/DualOS-files) release, each named by its SHA-256, and `app-android/packages/remote.txt` names their source. The app updates itself from `update.json` in this repository's latest release.

---

## Safety Model

DualOS never flashes partitions or modifies One UI system partitions. Every destructive or root-privileged action requires explicit user confirmation and passes strict safety gates (`core/safety` + `oneos_root.sh` + `oneos_switch.sh`), including:
- Host lockscreen safety check (with a mandatory 5-second warning dialog if explicitly overridden)
- Read-only `DualOS Probe` build variant verified by `EditionsTest` and `ProbeApkCheckTask`
- Multiple guaranteed ways back to One UI: **DualOS** guest app ("Back to One UI"), Quick Settings tile, holding **Volume Up + Volume Down** for 3 seconds, or force-restarting with Power + Volume Down.

---

## Credits & Upstream Attribution

- **[OneOS](https://github.com/fahadalijaved/OneOS)** — Original upstream OneOS application, framework patch architecture, and switcher engine that DualOS builds upon.
- **[OneLineage](https://github.com/WeWaffles/OneLineage)** — Original session switcher concepts and shell architecture.
- **[LineageOS](https://lineageos.org)**, **[Project Infinity-X](https://github.com/ProjectInfinity-X)** and **[Evolution X](https://evolution-x.org)** — Supported Android 16 QPR0 GSIs.
- **Jetpack Compose & Material 3 Expressive** — AndroidX UI toolkit (Apache 2.0 License).

*Not affiliated with Samsung, Google, LineageOS, Project Infinity-X, or Evolution X. Galaxy, One UI, and Android are trademarks of their respective owners.*
