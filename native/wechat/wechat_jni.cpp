// JNI bridge for the WeChat QRCode fallback engine (v1.0.167).
//
// Surface is deliberately tiny: one init with the four model
// paths, one decode that takes a tightly packed grayscale
// image and returns the decoded strings, with corner points
// written into a caller-provided float array (8 floats per
// result, same order). All decode logic lives in wechat_core
// .cpp, shared with the desktop measurement CLI.
//
// Contract with the Kotlin side (qr/WeChatQrEngine.kt):
//   nativeInit(...)  -> true once the models loaded; false on
//                       any problem (engine stays unusable).
//   nativeDecode(...)-> null on a native-level failure (the
//                       Kotlin side latches the engine off for
//                       the session, like the zxing-cpp bridge);
//                       an empty array is an ordinary miss.
#include <jni.h>

#include <mutex>
#include <string>

#include "wechat_core.h"

namespace {

tuxunqr::WechatEngine g_engine;
std::mutex g_mutex;

std::string ToStdString(JNIEnv* env, jstring value) {
    if (value == nullptr) return std::string();
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return std::string();
    std::string out(chars);
    env->ReleaseStringUTFChars(value, chars);
    return out;
}

}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_tuxunqr_android_qr_WeChatQrEngine_nativeInit(
    JNIEnv* env, jobject /* thiz */,
    jstring detector_prototxt, jstring detector_model,
    jstring super_resolution_prototxt, jstring super_resolution_model) {
    std::lock_guard<std::mutex> lock(g_mutex);
    try {
        const bool ok = g_engine.init(
            ToStdString(env, detector_prototxt),
            ToStdString(env, detector_model),
            ToStdString(env, super_resolution_prototxt),
            ToStdString(env, super_resolution_model));
        return ok ? JNI_TRUE : JNI_FALSE;
    } catch (...) {
        return JNI_FALSE;
    }
}

JNIEXPORT jobjectArray JNICALL
Java_com_tuxunqr_android_qr_WeChatQrEngine_nativeDecode(
    JNIEnv* env, jobject /* thiz */,
    jbyteArray gray, jint width, jint height, jfloatArray points_out) {
    std::lock_guard<std::mutex> lock(g_mutex);
    try {
        if (gray == nullptr || points_out == nullptr ||
            width <= 0 || height <= 0) {
            return nullptr;
        }
        const jsize capacity = env->GetArrayLength(points_out) / 8;
        if (capacity <= 0) return nullptr;
        const jsize needed = width * height;
        if (env->GetArrayLength(gray) < needed) return nullptr;

        jbyte* bytes = env->GetByteArrayElements(gray, nullptr);
        if (bytes == nullptr) return nullptr;
        std::vector<tuxunqr::WechatHit> hits = g_engine.decode(
            reinterpret_cast<const unsigned char*>(bytes),
            width, height, capacity);
        env->ReleaseByteArrayElements(gray, bytes, JNI_ABORT);
        if (g_engine.failed()) return nullptr;

        jclass string_class = env->FindClass("java/lang/String");
        if (string_class == nullptr) return nullptr;
        jobjectArray texts = env->NewObjectArray(
            static_cast<jsize>(hits.size()), string_class, nullptr);
        if (texts == nullptr) return nullptr;
        std::vector<float> points(hits.size() * 8, 0.f);
        for (size_t i = 0; i < hits.size(); i++) {
            jstring text = env->NewStringUTF(hits[i].text.c_str());
            if (text == nullptr) return nullptr;
            env->SetObjectArrayElement(texts, static_cast<jsize>(i), text);
            env->DeleteLocalRef(text);
            for (int k = 0; k < 8; k++) {
                points[i * 8 + k] = hits[i].points[k];
            }
        }
        if (!points.empty()) {
            env->SetFloatArrayRegion(
                points_out, 0, static_cast<jsize>(points.size()),
                points.data());
        }
        return texts;
    } catch (...) {
        return nullptr;
    }
}

}  // extern "C"
