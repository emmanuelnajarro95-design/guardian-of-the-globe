# PSP Android port — Ben 10: Protector of Earth

Status: research decision + reusable Android ARM64 core proof passed. No Ben 10 PSP gameplay or Android device compatibility is claimed yet.

## Target

This branch is for a **game-specific Android port of the PSP edition of Ben 10: Protector of Earth**. It is not a promise to ship a general-purpose PSP emulator. The PS2 edition remains a separate, game-specific native-recompilation target.

The PSP executable and game data must come from the user's own lawful copy. Keep disc images, decrypted modules, extracted assets, generated game code, saves, memory dumps and traces out of this public repository and out of CI artifacts.

## Chosen technical direction: static recompilation profile

Start from **PSPRecomp-MSAE** at the immutable upstream commit:

- Repository: https://github.com/coole42-pixel/PSPRecomp-MSAE
- Pinned commit: `9c6e467184bd25cb9c5201252905fe951ad41ab1`
- Framework license: MIT (profile dependencies retain their own notices).

This framework analyzes PSP Allegrex/MIPS executables and emits C++ translation units for ahead-of-time compilation. It has a reusable core and a per-game profile boundary. The upstream tree currently documents profiles for GTA: Vice City Stories and MotorStorm: Arctic Edge, but **does not contain a Ben 10 profile**. We must create and validate one; the framework is not a ready-made Ben 10 port.

Why this is the first candidate:
- It follows the native AOT direction requested for this project.
- It separates shared CPU/ELF/runtime code from title-specific HLE, renderer, media and input work.
- Its reusable core is MIT-licensed, avoiding an automatic GPL change to this project's current MIT base. Any chosen profile dependency still needs a separate license review.

Alternatives considered:
- `Tzeentchnet/psp-recomp` has more mature title-specific work for Killzone: Liberation and Metal Gear Acid, including audio and renderer components, but the documented host paths are Windows D3D12 and Apple Silicon SDL3/Vulkan. It has no documented Android target and is GPL-2.0-or-later because it incorporates PPSSPP-derived code. Keep it as a fallback research candidate, not a drop-in Android solution.
- `sp00nznet/psprecomp` is an early C implementation with a useful Allegrex/HLE base, but its own status notes say the PSP game can be recompiled and run without complete rendered gameplay/audio. It is not the first candidate for this 3D title.
- PPSSPP remains a correctness reference during development, not the product architecture selected for this single-game PSP port. A comparison oracle does not mean the released app has to ship an emulator.

## What the Android proof does — and does not — establish

Workflow: `.github/workflows/psp-aot-core-android.yml`

The workflow pins the framework commit, runs its generic host tests, then cross-compiles its reusable static core for Android `arm64-v8a` with the NDK.

A passing result proves only that this reusable code can be built for that Android ABI. It does **not** prove:
- that Ben 10's executable is fully analyzed or recompiled;
- that the PSP kernel imports, threads, callbacks, modules, VFPU or media paths are supported for this title;
- that the PSP Graphics Engine renderer works on Android;
- that audio, controls, saves, suspend/resume or a playable APK work;
- that the result is faster than PPSSPP or runs acceptably on a low-end phone.


## Verified framework build — 2026-12-26

GitHub Actions run [#52023769021](https://github.com/emmanuelnajarro95-design/guardian-of-the-globe/actions/runs/52023769021) completed successfully on branch `android-port` at commit `28b0feebcde981b3f121bd7489d393d159abf66e`.

Verified steps:
- Fetched the exact pinned PSPRecomp-MSAE commit `9c6e467184bd25cb9c5201252905fe951ad41ab1`.
- Built the generic host tools and ran the framework tests successfully.
- Cross-compiled the `psprecomp_core` static library with Android NDK 29.0.14206865 for `arm64-v8a` / Android API 28.
- Uploaded artifact `psprecomp-core-android-arm64-experimental` (Actions artifact ID `17941710879`; the artifact is temporary and is not part of the source tree).
- Downloaded and inspected the resulting archive: 12,157,512 bytes uncompressed, 11 object files; sampled objects are ELF64 AArch64. Archive SHA-256: `e1a5c828b729101889ba68871f0bc29d683fa8132b8d67ff31d26be26903ca6c`.

This closes only the reusable-core ABI/build gate. It is not a Ben 10 profile, Android shared library, APK, renderer, or playable game. No game image or game-derived files were used in this CI run.

## Ben 10 profile work still required

1. Identify and fingerprint the exact PSP release supplied by the user: region/disc ID, image hash, executable hashes and module inventory. Do not mix US/EU revisions or assume one executable layout fits every release.
2. Analyze the local executable and required PRX modules; map the boot contract, relocations, imports/exports, callbacks, indirect code targets and overlays.
3. Generate AOT C++ and build a coverage report for Allegrex, FPU and VFPU instructions. Any unsupported operation must fail visibly or use a deliberate, tested fallback; never silently replace it with a no-op.
4. Implement the title's observed PSP kernel/HLE needs, filesystem, module loading, timers, threads, controller and savedata behavior.
5. Implement and validate the PSP Graphics Engine (GE) path and texture/framebuffer semantics. Use an Android-capable renderer such as Vulkan only after a deterministic software/reference path is available. This is likely a major engineering task.
6. Implement PSP audio and any movie/media playback paths needed by the title.
7. Add an Android app host with the game's touch layout, controller support, file selection, pause/resume, audio focus, saves and lifecycle.
8. Compare fixed CPU traces, inputs, audio behavior and frame captures against PPSSPP during development. PPSSPP is an oracle for correctness, not a shipped runtime requirement.
9. Test sustained gameplay on a real low-end phone, beginning with the Redmi A5 reference class. Measure frame-time percentiles, frame pacing, CPU/GPU load, memory peak, audio underruns, input latency, loading time and thermals.

## Low-end performance policy

- Default PSP rendering target: the original 480×272 guest resolution (1x), without post-processing or expensive filters.
- Avoid runtime recompilation in gameplay where static coverage is proven; generated code should be built ahead of time.
- Use measured hot paths and bounded memory/cache budgets. Do not add speculative per-frame work or allocate repeatedly in render/audio loops.
- Keep CPU, GE/GPU, audio and file I/O measurements separate so a GPU bottleneck is not "fixed" by compiler flags.
- A 60 FPS target is not promised. First establish that the title behaves correctly; then tune to a stable frame-time target supported by the device.
- Do not call the port "optimized" until sustained tests on the actual target phone pass.

## Immediate next gates

1. Establish the exact local-only Ben 10 PSP executable identity and module inventory from the user's own copy.
2. Create the initial `ben10_poe_psp` profile and generate a coverage report for one deterministic executable module.
3. Prove a bounded native code route with CPU/VFPU tests and PPSSPP differential traces before touching the renderer.
4. Implement the minimum title-specific HLE, module-loading and savedata services required by that route.
5. Bring up the GE renderer and audio/media paths with fixed reference frames and audio checks.
6. Package an Android ARM64 prototype only after the native host links; then validate it on the actual low-end phone.

References:
- PSPRecomp-MSAE and its profile model: https://github.com/coole42-pixel/PSPRecomp-MSAE
- PSP hardware Allegrex overview: https://www.ppsspp.org/docs/psp-hardware/cpu/allegrex-overview/
- Tzeentchnet PSP static-recompiler runtime: https://github.com/Tzeentchnet/psp-recomp
- Redmi A5 reference specifications: https://www.mi.com/latin-es/product/redmi-a5/specs/
