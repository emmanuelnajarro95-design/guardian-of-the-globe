# Android port — technical assessment and work plan

This branch is the isolated Android-port work area. The upstream project and the `main` branch are left unchanged.

## Verified starting point

- Upstream: `EliasM108/guardian-of-the-globe`.
- This repository is a fork of that upstream.
- Default branch at fork creation: `main`.
- Work branch: `android-port`.
- The upstream README describes a Windows 10/11 x64 desktop launcher and a native PC recompilation workflow for Ben 10: Protector of Earth.
- The top-level CMake project uses C++20 and requires Clang. It has explicit `WIN32` and `EMSCRIPTEN` branches; this does not establish Android/NDK support.
- The repository includes a C# desktop launcher (`app/`) and Windows-specific host code. The existing Windows executable is not an Android app.

## Important status

No Android APK has been built, and Android support is not implemented yet. Creating this branch is only repository preparation. Do not describe the current project as Android-compatible until an Android NDK build and device tests pass.

## Porting plan

### Phase 1 — platform and dependency audit
- Identify all Windows-only APIs, launcher dependencies, SDL/audio/input dependencies, graphics backend requirements, and runtime dynamic-loading assumptions.
- Check whether the runtime and generated game code can be compiled for Android ARM64 with the Android NDK and Clang.
- Separate desktop launcher code from reusable recompilation/runtime code.
- Record each blocker with its source file and a reproducible build/test.

### Phase 2 — Android build target
- Add an Android-specific CMake/toolchain configuration without changing existing Windows behavior.
- Build the reusable runtime and generated game code for `arm64-v8a`.
- Replace or isolate unsupported Windows APIs; do not add placeholder stubs that silently break gameplay.
- Decide how the runtime compiler/live-code generation will work on Android. This is a major compatibility question and must be tested, not assumed.

### Phase 3 — Android application shell
- Create a native Android application shell (Java/Kotlin or a supported native activity) that loads the ARM64 native library.
- Add lifecycle, storage, permissions, audio focus, and safe save-data handling.
- Keep user-supplied disc images on the user's device. Never commit or distribute disc images, game executable data, or copyrighted game assets.

### Phase 4 — controls, graphics, and performance
- Add configurable touch controls and controller support.
- Validate the Vulkan path on real Android devices; provide a supported fallback only if the renderer can genuinely use it.
- Add scalable resolution and frame pacing options.
- Benchmark on target hardware before making any FPS claims.

### Phase 5 — verification and release
- Build a debug APK in CI, install it on an ARM64 Android device, and test startup, compilation, gameplay, audio, controls, suspend/resume, and saves.
- Publish an APK only after reproducible successful tests and legal review of included files.

## First engineering gate

Before writing Android-specific code, complete Phase 1. The main risk is not the APK wrapper: it is whether the existing runtime, dynamic recompilation, graphics, and platform APIs can be built and run correctly under Android.

## Android-native PS2 runner wiring

The Android app now delegates to the top-level PS2 CMake project. With a populated `generated/<game>` directory, CMake builds an ARM64 SDL entry library named `libmain.so` that links `ps2runtime`, `ps2game`, the existing PS2 host/window implementation, and the game-specific generated EE/VU translation units. SDL2 is statically linked into this library.

The Android launcher imports the user's own `.iso` through the Android document picker, copies it into app-private storage, and passes its path plus the per-game save directory to the native PS2 runner. The image itself is not packaged into the APK.

Use `bash scripts/build_android.sh <name> <owned-game.iso>` on a machine with the Android SDK/NDK and Gradle 8.7. It runs the repository's exploration/AOT generation and then Gradle's `arm64-v8a` build. The Android runner disables runtime EE/VU compilation because Android does not ship a desktop C++ compiler; unknown EE code therefore remains a visible coverage failure.

The no-profile CI APK is an integration test only. It compiles and links the Android PS2 runtime and Android host bridge but does not contain the Ben 10 game profile. No playable APK or Redmi A5 performance result is claimed until a populated game-specific build boots and is tested on-device.
