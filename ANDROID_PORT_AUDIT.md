# Android port audit — first pass

Branch: `android-port`

This audit began as a source-level review. The Android ARM64 runtime-only CI build has since passed (details below); no full game build, APK build, or Android device test has passed.

## Confirmed blockers and risks

1. **The existing launcher is Windows-only.** `app/Launcher.cs` uses Windows Forms, Windows PowerShell, Windows certificate-store APIs, and `WINDIR\System32\WindowsPowerShell\v1.0\powershell.exe`. It cannot be reused as the Android app shell. A separate Android application entry point is required.

2. **The host runner is desktop-oriented.** `host/main.cpp` contains platform-specific process/log handling and an optional window path (`PS2_WINDOW`). The Android build must choose a mobile-capable surface/input/audio integration and audit all host APIs, not simply compile the Windows launcher.

3. **Runtime live recompilation is a major Android blocker.** `runtime/src/live_build.cpp` starts external compiler processes using `posix_spawn` on POSIX and discovers a host C++ compiler. The EE and VU live-compilation paths call `lb::find_compiler()`. Android does not provide a normal desktop compiler executable in the app sandbox. We must decide and prove one of these approaches:
   - compile all required game code ahead of time and disable runtime compilation only if tests prove no required code is missed; or
   - provide a supported, legally distributable in-app compilation toolchain and validate Android execution, storage, and linker constraints.
   
   This decision must be made before claiming a working Android port.

4. **Graphics backend needs a separate Android validation.** CMake's current GPU path links a prebuilt `wgpu-native` static library and platform libraries. The current configuration does not demonstrate an Android ARM64 wgpu build or Vulkan surface integration. The correct Android dependency/build artifacts and surface lifecycle need to be supplied and tested.

5. **The project is not currently an Android project.** The inspected CMake configuration defines generic C++20 runtime targets and Windows/Emscripten branches, but no Android Gradle/NDK application target or Android ABI packaging was found in the inspected top-level setup.

## Proposed implementation order

1. Inventory all source references to Windows APIs, POSIX process spawning, dynamic library loading, SDL/window/audio/input, and filesystem paths.
2. Build the runtime/tooling for Android ARM64 with the NDK in a minimal test target before building the game app.
3. Resolve live compilation with a testable design.
4. Add a minimal Android shell and native library loading.
5. Add Vulkan/surface integration, touch controls, lifecycle and save paths.
6. Run device tests and performance benchmarks before setting FPS targets.

## Do not do yet

- Do not replace the top-level CMake file wholesale.
- Do not remove live compilation without proving the game's runtime code paths still work.
- Do not commit disc images, generated game code, copyrighted assets, or other user game files.
- Do not claim an APK exists until a real Android build succeeds.


## Verified after the first Android CI build

- GitHub Actions run [#52017592066](https://github.com/emmanuelnajarro95-design/guardian-of-the-globe/actions/runs/52017592066), commit `6e0aa05d310d87403db99d018f95ac6cf4c10c86`, completed successfully on `android-port`.
- The workflow configured the Android NDK for `arm64-v8a` at Android API 28 and built only the `ps2runtime` CMake target. This proves that the base runtime sources compile for that ABI. It does **not** prove that generated game code, the desktop host, graphics, audio presentation, or an APK builds.
- The CI workflow did not fetch or build `wgpu-native`. Top-level CMake enables `PS2_GPU` only when the Emscripten path is used or a `third_party/wgpu-native/lib/libwgpu_native.a` file exists. The passing CI result therefore does not validate the GPU path.
- `scripts/fetch_wgpu.sh` currently lists release packages for Linux, macOS, and Windows, but no Android package.
- `runtime/src/gs/gpu/gpu.hpp` defines surface kinds for X11, Wayland, Canvas, Win32, and Metal. It has no Android native-window kind. `gpu.cpp::attach_surface` likewise has no Android `ANativeWindow` surface branch.
- The repository's `web/shell.html` already contains touch-control UI, but it belongs to the Emscripten/WebAssembly frontend. It is not an Android application and does not remove the need for a native Android host or a deliberate WebView-based alternative.
- The `app/` folder contains the existing desktop C# / PowerShell launcher, not an Android app.

## Updated next engineering gates

1. Select and prove the Android rendering route: build a compatible Android `wgpu-native` dependency and add an Android native-window surface, or implement and benchmark a real alternative. Do not silently fall back to a blank or excessively slow frame path.
2. Build the game-specific generated code from the user's own disc image in a controlled build process. Keep the image, extracted game files, and generated copyrighted game code out of the public repository and release artifacts.
3. Add the Android app entry point, lifecycle and storage integration, connect the runtime and renderer, then map touch controls to the game's controller input.
4. Add a CI job that produces a debug APK, then verify installation and boot on a real ARM64 Android device before calling the port playable.


## Android native-window handoff

- The Android Vulkan surface build passed in Actions run [#52018116074](https://github.com/emmanuelnajarro95-design/guardian-of-the-globe/actions/runs/52018116074): NDK configuration, pinned wgpu download/hash check, GPU-enabled runtime compile and GPU test executable link all succeeded.
- SDL 2.32.10's Android window backend explicitly avoids creating an EGL surface for windows marked `SDL_WINDOW_VULKAN`, preserving the `ANativeWindow` for Vulkan. Its SysWM structure exposes `SDL_SYSWM_ANDROID` and `info.android.window`.
- The Android host handoff now maps SDL's Android native window into the shared `WindowTarget` / `SurfaceTarget` enum path. The renderer build does not yet prove that a real Android activity creates, retains, resizes and presents to that surface; this requires Android SDL app integration and device testing.


## Android APK shell milestone (not playable yet)

The next Actions job builds an installable ARM64 SDL Android shell APK. This shell is a device smoke-test screen only: it does not include Ben 10 game data, generated game-specific recompilation code, the runtime launcher, or functional gameplay. It must not be described as a playable game APK. The existing runtime/Vulkan/SDL host compile checks remain separate from the Gradle APK target.


## Android PS2 runner integration (current milestone)

- The Android Gradle/CMake project now delegates to the repository's top-level PS2 build instead of compiling an unrelated SDL-only test screen.
- When `PS2_GENERATED` points to a populated `generated/<game>` folder, the top-level CMake builds the actual `host/main.cpp` + SDL window host as Android `libmain.so`, linking the game's generated EE/VU code and the PS2 runtime for `arm64-v8a`.
- SDL2 is statically linked into `libmain.so`; the Android SDL activity loads that shared object and passes the selected ISO, game-data directory, and memory-card path to the existing PS2 runner.
- A no-profile integration APK links the Android PS2 runtime and compiles the Android host bridge, but intentionally reports that no game profile is installed. It is not a playable release.
- `scripts/build_android.sh <name> <owned-game.iso>` runs the existing code-discovery/AOT pipeline and then cross-compiles the resulting game-specific sources into the Android APK. The ISO and generated game sources stay out of the public repository.
- Android launches with EE/VU live compilation disabled: missing EE code is reported as a coverage gap rather than invoking a desktop Clang executable inside the Android app. Discovery must capture the code needed by the title before the APK can boot reliably.

**Not yet verified:** populated Ben 10 generated profile, successful game-specific APK link, install on a real Android device, or gameplay. CI integration builds without game-specific sources prove only the runtime/host link.
