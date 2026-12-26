# Android port audit — first pass

Branch: `android-port`

This is a source-level audit only. No Android NDK configure/build or device test has been run.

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
