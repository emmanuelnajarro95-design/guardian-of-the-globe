# PSP support plan for Android

Status: planned. The current Android APK is still an SDL smoke-test shell; it does not run PS2 or PSP games.

## Goal

Add PSP game support to the same Android app, alongside the separate PS2 path. The user selects a PSP game image they already own and launches it from the app. Target ABI is `arm64-v8a`.

## Correct engine boundary

- Keep the existing PS2 native-recompilation runtime and its generated game code dedicated to PS2.
- Use upstream **PPSSPP** as the PSP emulation engine. PSP images cannot be passed to the PS2 recompilation pipeline.
- Prefer integrating PPSSPP's Android frontend/activity and native engine as a separately maintained PSP module inside the final app. Do not fork or rewrite the PSP CPU/GPU emulation.
- Keep the PS2 and PSP rendering/input lifecycles isolated; they may share app-level navigation and file selection, but not emulator internals.

PPSSPP is a C++ PSP emulator with ARM64 dynamic recompilation and an Android build documented upstream. It is GPL-2.0-or-later. The current project is MIT-licensed, so bundling PPSSPP requires a deliberate GPL-compliant distribution plan: preserve its license and third-party notices, publish the corresponding source and our modifications as required, and do not imply that the existing MIT license overrides PPSSPP's license.

## Intended app behavior

1. Home screen offers separate **PS2** and **PSP** entries.
2. The PSP entry opens an Android Storage Access Framework picker so the user can select their own game file without broad storage permissions.
3. Initial PSP validation target: `.iso` and `.cso`. Add other PPSSPP-supported formats only after testing their file-picker and launch paths.
4. Launch the selected game through PPSSPP's Android frontend, with touch controls, physical controller support, and PPSSPP save data kept separate from PS2 saves.
5. Keep PSP settings independent: renderer (Vulkan/OpenGL ES where supported), internal resolution, frameskip, audio, and control layout. Use conservative defaults and validate on real ARM64 phones before promising performance.

## Implementation gates

### Gate 1 — upstream build proof

- Pinned upstream PPSSPP revision for the first prototype: `29f0a23d470b160606fe0c25f0f663baa3b8d226` (upstream `master` at the time this plan was added).
- The manual workflow `.github/workflows/ppsspp-arm64-prototype.yml` fetches that exact commit and its submodules, restricts the build to `arm64-v8a`, and attempts to produce a separate PPSSPP Android prototype APK.
- Upstream configuration at that revision uses AGP 9.5.3, Gradle 9.9.3, compileSdk 37, and NDK 29.0.14206865. The prototype workflow uses those values; it must not replace this project's existing Gradle configuration.
- Upload a separate PSP prototype APK as a build/test artifact only. It must not be described as the combined product.
- This workflow has been added but has not yet been run or verified.

### Gate 2 — integrate into this app

- Decide and implement the Android Gradle/manifest/module merge without replacing the existing PS2 shell or breaking its build.
- Package PPSSPP's required native libraries, assets, activity/frontend, GPL license, and corresponding source/third-party notices.
- Add a real home screen and a PSP file-picker/launch path.
- Keep game images, firmware dumps, save files, and generated game data out of the public repository and CI artifacts.

### Gate 3 — validation

- Confirm the PSP core starts a legally obtained test image on an ARM64 Android device.
- Test touch controls, gamepad input, pause/resume, rotation, audio, save/load, and app lifecycle.
- Test Vulkan and OpenGL ES fallback behavior and tune settings for lower-powered devices.
- Only then describe PSP support as working.

## Current blockers / facts

- The current APK is only an SDL smoke-test screen and has no game engine connected.
- The current app build uses AGP 8.6.1, Gradle 8.7, compileSdk 35 and SDL 2.32.10.
- The upstream PPSSPP Android project has its own Gradle/CMake configuration, Android frontend, assets, and native build. Its toolchain is newer than this shell. These configurations must be reconciled deliberately; do not copy its root Gradle files over this project blindly.
- The first implementation should prove an upstream PPSSPP Android build before changing the app's existing build system.

## Legal/content boundaries

- The app must not include commercial PSP game images or game-specific copyrighted assets.
- Users provide their own legally obtained game images. The app only provides the emulator and a file picker.
- Keep PPSSPP's license, copyright notices, source availability, and all third-party licenses with any distributed build.
