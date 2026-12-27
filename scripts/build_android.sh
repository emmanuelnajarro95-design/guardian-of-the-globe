#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
usage() {
  echo "usage: scripts/build_android.sh <game-name> <owned-game.iso>"
  echo "Runs the PS2 code-discovery/AOT build and cross-compiles its game code for Android ARM64."
}
[ "$#" -ge 2 ] || { usage; exit 2; }

name="$1"
source_path="$2"
if ! [[ "$name" =~ ^[A-Za-z0-9._-]+$ ]] || [[ "$name" == .* ]]; then
  echo "Invalid game name: use letters, digits, dot, underscore and dash." >&2
  exit 2
fi
[ -f "$source_path" ] || { echo "Disc image not found: $source_path" >&2; exit 1; }
source_path="$(cd "$(dirname "$source_path")" && pwd)/$(basename "$source_path")"

for command in curl tar unzip zipinfo gradle sha256sum; do
  command -v "$command" >/dev/null || { echo "$command is required." >&2; exit 1; }
done
[ -n "${ANDROID_HOME:-}${ANDROID_SDK_ROOT:-}" ] || {
  echo "Set ANDROID_HOME or ANDROID_SDK_ROOT to an installed Android SDK." >&2
  exit 1
}

# Fetch pinned Android build dependencies. The disc and game-generated C++ stay out of the public repository.
mkdir -p "$ROOT/third_party/SDL" "$ROOT/third_party/wgpu-native-android"
if [ ! -f "$ROOT/third_party/SDL/CMakeLists.txt" ]; then
  curl --fail --location --retry 3 "https://github.com/libsdl-org/SDL/releases/download/release-2.32.10/SDL2-2.32.10.tar.gz" -o /tmp/SDL2-2.32.10.tar.gz
  echo "5f5993c530f084535c65a6879e9b26ad441169b3e25d789d83287040a9ca5165  /tmp/SDL2-2.32.10.tar.gz" | sha256sum --check -
  tar -xzf /tmp/SDL2-2.32.10.tar.gz --strip-components=1 -C "$ROOT/third_party/SDL"
  rm -f "$ROOT/third_party/SDL/android-project/gradle/wrapper/gradle-wrapper.jar"
fi
if [ ! -f "$ROOT/third_party/wgpu-native-android/lib/libwgpu_native.a" ]; then
  curl --fail --location --retry 3 "https://github.com/gfx-rs/wgpu-native/releases/download/v29.0.1.1/wgpu-android-aarch64-release.zip" -o /tmp/wgpu-android-aarch64-release.zip
  echo "721741f1b05a20c1738166bedf7a5efb2ba4b382da689526d3fc33de22bdd573  /tmp/wgpu-android-aarch64-release.zip" | sha256sum --check -
  unzip -q /tmp/wgpu-android-aarch64-release.zip -d "$ROOT/third_party/wgpu-native-android"
fi

# The project script explores the user's disc and generates the EE/VU AOT source profile.
"$ROOT/scripts/port.sh" "$name" "$source_path" --native-only
generated="$ROOT/generated/$name"
if [ ! -f "$generated/table.cpp" ] || ! grep -q 'register_generated_code' "$generated/table.cpp" ||
   [ ! -f "$generated/units.hpp" ] ||
   ! find "$generated" -maxdepth 1 -type f -regextype posix-extended -regex '.*/(m_.*_)?unit_[0-9A-F]{4}\.cpp' -print -quit | grep -q . ||
   ! grep -R -q --include='*.cpp' 'register_generated_vu' "$generated"; then
  echo "Incomplete PS2 AOT profile in $generated: expected EE table/units and a VU registration implementation." >&2
  exit 1
fi

gradle --no-daemon --project-dir "$ROOT/android-app" \
  -Pps2GeneratedDir="$generated" -Pps2AotProfileValidated=true assembleDebug

apk="$ROOT/android-app/app/build/outputs/apk/debug/app-debug.apk"
[ -s "$apk" ] || { echo "Android APK was not produced." >&2; exit 1; }
zipinfo -1 "$apk" | grep 'lib/arm64-v8a/libmain.so' >/dev/null || {
  echo "APK does not contain the ARM64 PS2 runner library." >&2
  exit 1
}
out="$ROOT/build/android-$name"
mkdir -p "$out"
cp "$apk" "$out/Ben10-Protector-of-Earth-Android-arm64-debug.apk"
echo "Built APK: $out/Ben10-Protector-of-Earth-Android-arm64-debug.apk"
echo "Import the same PS2 disc edition and region used during AOT generation."
