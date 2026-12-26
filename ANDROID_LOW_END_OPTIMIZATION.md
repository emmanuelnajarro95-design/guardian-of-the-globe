# Android low-end performance requirements

Status: requirements and test plan. No low-end performance result is claimed yet.

## Product rule

The Android build must not be considered finished merely because it installs or displays a shell screen. It must run acceptably on modest Android hardware, with the Redmi A5 as the first practical reference device when available. Performance must be measured on the actual phone; CI compilation is not a performance benchmark.

The goal is not to wrap a desktop emulator in an APK and call that an optimized port.

## Reference device class

Xiaomi's official Redmi A5 specifications list:
- UNISOC T7250 octa-core CPU, up to 1.8 GHz.
- 3 GB + 64 GB or 4 GB + 128 GB configurations, LPDDR4X RAM and eMMC 5.1 storage.
- 1640 x 720 display.

The OS and background applications reduce the memory available to the game. Keep both 3 GB and 4 GB configurations in mind. Do not treat virtual RAM expansion as physical RAM.

Reference: https://www.mi.com/latin-es/product/redmi-a5/specs/

## Separate engine strategy

### PS2 — Ben 10: Protector of Earth

Keep the per-game native recompilation approach. The point is to translate the title's game code to ARM64 ahead of time where the project supports it, rather than shipping a generic PS2 emulator wrapper. The PS2 runtime still has to implement the required system hardware, timing, audio, graphics, and input behavior.

Important current blocker: the repository's live EE/VU compilation paths spawn an external C++ compiler while the game runs. Android does not provide that desktop toolchain in the app sandbox. Do not claim a working Android port until the generated code path is integrated and that runtime compilation dependency is resolved and tested. Do not simply disable live compilation without proving that the game still boots and plays correctly.

### PSP — PPSSPP

Use PPSSPP as a separate general PSP engine, not as a single-game port. Its value is that the PSP section can support multiple user-supplied PSP game images. Do not pretend that bundling PPSSPP makes one PSP title a native recompilation.

Keep the PSP and PS2 rendering, save-data and runtime paths separate while sharing app navigation and the file picker.

## Optimization requirements

1. **Resolution and GPU load:** provide a low-end profile with native/1x rendering where appropriate, no optional post-processing, conservative texture filtering, and no expensive effects by default. Do not upscale to the phone's full display resolution unless the device can sustain it.
2. **CPU:** profile hot paths before optimizing; avoid per-frame allocations, redundant synchronization, and unnecessary work. For PS2, use ahead-of-time generated native code where possible and resolve the live-compiler blocker instead of compiling large code modules during gameplay.
3. **Memory:** budget for a 3 GB device with Android running. Stream or cache assets deliberately, release unused buffers, cap texture/audio caches, and handle low-memory callbacks without crashing.
4. **Thermals and battery:** measure sustained play, not just a short opening screen. Avoid claiming performance from a brief benchmark before thermal throttling can occur.
5. **Frame pacing:** measure average and 1% low frame times, stutter, audio underruns, and input latency. Do not promise a frame rate until the specific title and real hardware have been tested.
6. **Storage and loading:** avoid unnecessary copies of disc/game data, use buffered reads, and measure cold and warm load times.
7. **Controls and lifecycle:** test touch input, pause/resume, screen rotation, audio focus, and background/foreground transitions on the phone.

For PPSSPP's low-end profile, start with its documented 1x rendering resolution and effects disabled; test Vulkan and OpenGL on the target phone rather than assuming one backend always wins. Frameskip is a last-resort compatibility/performance option because it may affect smoothness. Keep hardware transform enabled unless a specific measured case proves otherwise.

## Acceptance tests before calling it optimized

- Build and launch on an actual Redmi A5 (record exact RAM variant and Android build).
- Test the first title from boot through several representative gameplay areas, menus, cutscenes, and save/load.
- Record frame-time distributions, frame pacing, CPU/GPU utilization where available, memory high-water mark, load times, audio stability, temperature trend, and crashes.
- Run a sustained session long enough to reveal thermal throttling and memory pressure.
- Verify a usable low-end preset and a higher-quality preset; never hide poor results behind a benchmark-only scene.
- Repeat tests after meaningful engine or graphics changes.

Until these tests pass, describe the app as a development build, not as optimized for low-end phones.

## Current known state

The current SDL APK is only a smoke-test shell and has no game engine or gameplay. The CI builds prove that certain native components compile for ARM64; they do not prove gameplay, performance, or compatibility on the Redmi A5.
