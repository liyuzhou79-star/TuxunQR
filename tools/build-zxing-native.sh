#!/usr/bin/env bash
# Builds libzxingcpp_android.so for both app ABIs from the
# pinned zxing-cpp 3.0.2 sources, with this repo's DataBar
# variant patch applied (v1.0.173). Run by the CI workflow
# before the Gradle build whenever the compiled libraries are
# not already cached; the outputs land in
# app/src/main/jniLibs/<abi>/ and are never committed.
# Provenance, the patch and why the wrapper is built in-house
# at all: docs/ZXING_BUILD.md.
set -euo pipefail

ZXING_VERSION="3.0.2"
ZXING_URL="https://github.com/zxing-cpp/zxing-cpp/archive/refs/tags/v${ZXING_VERSION}.tar.gz"
ZXING_SHA256="b063dacf384c7bb93ab2c3eea247cc06b4525330f0efa631907aa3029f7e2144"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${ZXING_BUILD_DIR:-$ROOT/.zxing-build}"
mkdir -p "$WORK"

cd "$WORK"
if [ ! -f "zxing-cpp-${ZXING_VERSION}.tar.gz" ]; then
    curl -fsSL -o "zxing-cpp-${ZXING_VERSION}.tar.gz" "$ZXING_URL"
fi
echo "${ZXING_SHA256}  zxing-cpp-${ZXING_VERSION}.tar.gz" | sha256sum -c -
SRC="$WORK/zxing-cpp-${ZXING_VERSION}"
if [ ! -d "$SRC" ]; then
    tar xzf "zxing-cpp-${ZXING_VERSION}.tar.gz"
fi

# Apply the in-repo patch exactly once (marker file in the
# extracted tree; a fresh extraction re-applies it).
PATCH_FILE="$ROOT/native/zxing/ZXingCpp-databar-variants.patch"
if [ ! -f "$SRC/.tuxunqr-databar-patch" ]; then
    (cd "$SRC" && patch -p1 --dry-run < "$PATCH_FILE" >/dev/null && \
        patch -p1 < "$PATCH_FILE")
    touch "$SRC/.tuxunqr-databar-patch"
fi

# Locate the Android NDK (preinstalled on the CI runner).
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [ -z "$NDK" ]; then
    for base in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk"; do
        if [ -n "$base" ] && [ -d "$base/ndk" ]; then
            NDK="$(ls -d "$base"/ndk/* | sort -V | tail -1)"
            break
        fi
    done
fi
if [ -z "$NDK" ] || [ ! -f "$NDK/build/cmake/android.toolchain.cmake" ]; then
    echo "Android NDK not found" >&2
    exit 1
fi
echo "Using NDK: $NDK"
TOOLCHAIN="$NDK/build/cmake/android.toolchain.cmake"
STRIP="$(ls "$NDK"/toolchains/llvm/prebuilt/*/bin/llvm-strip | head -1)"
JOBS="$(nproc)"

# Stage selection: the CI workflow calls this script once per
# stage so a failure is localised by the step list alone.
#   prep          downloads + patch + NDK (everything above)
#   build-<abi>   configure + build + strip one ABI
#   all           everything (default, local use)
STAGE="${1:-all}"

build_zxing() {
    local ABI="$1"
    local BUILD="$WORK/build-$ABI"
    local CPP_DIR="$SRC/wrappers/android/zxingcpp/src/main/cpp"
    # Build flags mirror the wrapper's own published build
    # (wrappers/android/zxingcpp/build.gradle.kts): RelWithDebInfo
    # (stripped below before packaging), NEON on; the STL is
    # c++_static so the shipped .so links only system libraries,
    # exactly like the AAR it replaces (DT_NEEDED checked).
    cmake -S "$CPP_DIR" -B "$BUILD" \
        -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
        -DANDROID_ABI="$ABI" \
        -DANDROID_PLATFORM=android-29 \
        -DANDROID_STL=c++_static \
        -DCMAKE_BUILD_TYPE=RelWithDebInfo \
        -DANDROID_ARM_NEON=ON
    cmake --build "$BUILD" --target zxingcpp_android -j "$JOBS"
    local OUT="$ROOT/app/src/main/jniLibs/$ABI"
    mkdir -p "$OUT"
    cp "$BUILD/libzxingcpp_android.so" "$OUT/libzxingcpp_android.so"
    "$STRIP" "$OUT/libzxingcpp_android.so"
    echo "built: $OUT/libzxingcpp_android.so"
}

case "$STAGE" in
    prep) ;;
    build-arm64-v8a) build_zxing arm64-v8a ;;
    build-armeabi-v7a) build_zxing armeabi-v7a ;;
    all)
        build_zxing arm64-v8a
        build_zxing armeabi-v7a
        ;;
    *) echo "unknown stage: $STAGE" >&2; exit 1 ;;
esac
