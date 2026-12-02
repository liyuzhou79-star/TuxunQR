#!/usr/bin/env bash
# Builds libtuxunqr_wechat.so for both app ABIs from pinned
# OpenCV sources (v1.0.167). Run by the CI workflow before the
# Gradle build whenever the compiled libraries are not already
# cached; the outputs land in app/src/main/jniLibs/<abi>/ and
# are never committed. Provenance, versions and checksums:
# docs/WECHAT_QRCODE.md.
set -euo pipefail

OPENCV_VERSION="4.10.0"
OPENCV_URL="https://github.com/opencv/opencv/archive/refs/tags/${OPENCV_VERSION}.tar.gz"
OPENCV_SHA256="b2171af5be6b26f7a06b1229948bbb2bdaa74fcf5cd097e0af6378fce50a6eb9"
CONTRIB_URL="https://github.com/opencv/opencv_contrib/archive/refs/tags/${OPENCV_VERSION}.tar.gz"
CONTRIB_SHA256="65597f8fb8dc2b876c1b45b928bbcc5f772ddbaf97539bf1b737623d0604cba1"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${WECHAT_BUILD_DIR:-$ROOT/.wechat-build}"
mkdir -p "$WORK"

cd "$WORK"
if [ ! -f "opencv-${OPENCV_VERSION}.tar.gz" ]; then
    curl -fsSL -o "opencv-${OPENCV_VERSION}.tar.gz" "$OPENCV_URL"
fi
if [ ! -f "opencv_contrib-${OPENCV_VERSION}.tar.gz" ]; then
    curl -fsSL -o "opencv_contrib-${OPENCV_VERSION}.tar.gz" "$CONTRIB_URL"
fi
echo "${OPENCV_SHA256}  opencv-${OPENCV_VERSION}.tar.gz" | sha256sum -c -
echo "${CONTRIB_SHA256}  opencv_contrib-${OPENCV_VERSION}.tar.gz" | sha256sum -c -
if [ ! -d "opencv-${OPENCV_VERSION}" ]; then
    tar xzf "opencv-${OPENCV_VERSION}.tar.gz"
fi
if [ ! -d "opencv_contrib-${OPENCV_VERSION}" ]; then
    tar xzf "opencv_contrib-${OPENCV_VERSION}.tar.gz"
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
#   prep            downloads + NDK (everything above the loop)
#   opencv-<abi>    configure + build OpenCV for one ABI
#   wrap-<abi>      configure + build + strip the JNI wrapper
#   all             everything (default, local use)
STAGE="${1:-all}"

build_opencv() {
    local ABI="$1"
    local BUILD="$WORK/opencv-build-$ABI"
    # The wrapper consumes the OpenCV BUILD tree: an install
    # tree of a trimmed static build can reference 3rdparty
    # archives it did not install (measured on the desktop
    # build, v1.0.167); the build tree is complete by
    # construction.
    if [ ! -f "$BUILD/OpenCVConfig.cmake" ]; then
        cmake -S "$WORK/opencv-${OPENCV_VERSION}" -B "$BUILD" \
            -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
            -DANDROID_ABI="$ABI" \
            -DANDROID_PLATFORM=android-29 \
            -DANDROID_STL=c++_static \
            -DOPENCV_EXTRA_MODULES_PATH="$WORK/opencv_contrib-${OPENCV_VERSION}/modules" \
            -DBUILD_LIST=core,imgproc,objdetect,dnn,wechat_qrcode \
            -DBUILD_SHARED_LIBS=OFF \
            -DCMAKE_POSITION_INDEPENDENT_CODE=ON \
            -DBUILD_TESTS=OFF -DBUILD_PERF_TESTS=OFF -DBUILD_EXAMPLES=OFF \
            -DBUILD_ANDROID_EXAMPLES=OFF -DINSTALL_ANDROID_EXAMPLES=OFF \
            -DBUILD_JAVA=OFF -DBUILD_ANDROID_PROJECTS=OFF \
            -DWITH_IPP=OFF -DWITH_OPENCL=OFF -DWITH_FFMPEG=OFF \
            -DWITH_GSTREAMER=OFF -DWITH_GTK=OFF -DWITH_QT=OFF \
            -DCMAKE_BUILD_TYPE=Release
    fi
    cmake --build "$BUILD" -j"$JOBS"
}

build_wrapper() {
    local ABI="$1"
    local BUILD="$WORK/opencv-build-$ABI"
    local WRAP="$WORK/wrapper-$ABI"
    cmake -S "$ROOT/native/wechat" -B "$WRAP" \
        -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
        -DANDROID_ABI="$ABI" \
        -DANDROID_PLATFORM=android-29 \
        -DANDROID_STL=c++_static \
        -DOpenCV_DIR="$BUILD" \
        -DCMAKE_BUILD_TYPE=Release
    cmake --build "$WRAP" -j"$JOBS"
    mkdir -p "$ROOT/app/src/main/jniLibs/$ABI"
    cp "$WRAP/libtuxunqr_wechat.so" "$ROOT/app/src/main/jniLibs/$ABI/"
    "$STRIP" "$ROOT/app/src/main/jniLibs/$ABI/libtuxunqr_wechat.so"
    ls -la "$ROOT/app/src/main/jniLibs/$ABI/libtuxunqr_wechat.so"
}

run_stage() {
    case "$STAGE" in
        prep) echo "prep done" ;;
        opencv-arm64-v8a) build_opencv arm64-v8a ;;
        opencv-armeabi-v7a) build_opencv armeabi-v7a ;;
        wrap-arm64-v8a) build_wrapper arm64-v8a ;;
        wrap-armeabi-v7a) build_wrapper armeabi-v7a ;;
        all)
            build_opencv arm64-v8a
            build_wrapper arm64-v8a
            build_opencv armeabi-v7a
            build_wrapper armeabi-v7a
            ;;
        *)
            echo "unknown stage: $STAGE" >&2
            return 2
            ;;
    esac
}

# Run the stage with output captured; on failure, mirror the
# log tail into check annotations (::error:: lines) so the
# failure is diagnosable through the API, then re-exit with
# the stage's own code.
LOG="$WORK/stage-${STAGE}.log"
set +e
run_stage 2>&1 | tee "$LOG"
RC=${PIPESTATUS[0]}
set -e
if [ "$RC" -ne 0 ]; then
    echo "stage $STAGE failed (rc=$RC); error context as annotations:"
    { grep -B2 -A8 -i "error" "$LOG" | head -n 40; echo "--- log tail ---"; tail -n 6 "$LOG"; } |
    while IFS= read -r line; do
        esc="$(printf '%s' "$line" | sed 's/%/%25/g; s/\r/%0D/g')"
        echo "::error::${esc}"
    done
    exit "$RC"
fi
echo "stage $STAGE done."
