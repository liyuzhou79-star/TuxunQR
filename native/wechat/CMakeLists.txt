# Build for the WeChat QRCode fallback engine (v1.0.167).
#
# Two products from one core (wechat_core.cpp):
#   - Android: shared library libtuxunqr_wechat.so (JNI bridge
#     in wechat_jni.cpp), statically linking the pinned OpenCV
#     build — built by the CI workflow, never committed.
#   - Desktop: wechat_cli measurement harness (wechat_main.cpp),
#     used by the engine-comparison bench; not shipped.
#
# OpenCV is located via OpenCV_DIR (the pinned 4.10.0 build's
# cmake package). See docs/WECHAT_QRCODE.md for provenance and
# the exact build recipe the CI workflow runs.
cmake_minimum_required(VERSION 3.18)
project(tuxunqr_wechat CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(CMAKE_CXX_VISIBILITY_PRESET hidden)
set(CMAKE_VISIBILITY_INLINES_HIDDEN ON)

# OpenCV's exported link interface names an Iconv::Iconv
# imported target that only exists if FindIconv ran in this
# project first (build-tree consumption); harmless elsewhere.
find_package(Iconv QUIET)
find_package(OpenCV REQUIRED COMPONENTS core imgproc objdetect dnn wechat_qrcode)

add_library(tuxunqr_wechat_core STATIC wechat_core.cpp)
target_include_directories(tuxunqr_wechat_core PUBLIC ${OpenCV_INCLUDE_DIRS})
target_link_libraries(tuxunqr_wechat_core PUBLIC ${OpenCV_LIBS})

if(ANDROID)
    add_library(tuxunqr_wechat SHARED wechat_jni.cpp)
    target_link_libraries(tuxunqr_wechat PRIVATE tuxunqr_wechat_core log)
    # Drop unreferenced static sections: the OpenCV static
    # archive set is much larger than what one QR module pulls.
    target_link_options(tuxunqr_wechat PRIVATE
        "-Wl,--gc-sections" "-Wl,--exclude-libs,ALL")
else()
    add_executable(wechat_cli wechat_main.cpp)
    target_link_libraries(wechat_cli PRIVATE tuxunqr_wechat_core)
endif()
