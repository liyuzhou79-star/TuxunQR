// Shared core of the WeChat QRCode fallback engine (v1.0.167).
//
// This file and wechat_core.cpp are the ONLY decode logic: the
// Android JNI bridge (wechat_jni.cpp) and the desktop measurement
// CLI (wechat_main.cpp) both call into this class, so what the
// bench measures is byte-for-byte the code that ships.
//
// The engine wraps OpenCV's cv::wechat_qrcode::WeChatQRCode
// (opencv_contrib 4.10.0). It reads QR codes only — that is all
// the upstream module does — and it is pure local computation:
// no network, no file access beyond the four model files handed
// to init().
#pragma once

#include <string>
#include <vector>

namespace tuxunqr {

struct WechatHit {
    std::string text;
    // Four corners (x, y) in input-image coordinates:
    // top-left, top-right, bottom-right, bottom-left — the same
    // order the app's other engines report.
    float points[8];
};

class WechatEngine {
public:
    WechatEngine();
    ~WechatEngine();

    WechatEngine(const WechatEngine&) = delete;
    WechatEngine& operator=(const WechatEngine&) = delete;

    // Loads the detector + super-resolution Caffe models.
    // Returns false (and the engine stays unusable) on any
    // problem: missing file, bad model, OpenCV error.
    bool init(const std::string& detector_prototxt,
              const std::string& detector_model,
              const std::string& super_resolution_prototxt,
              const std::string& super_resolution_model);

    bool ready() const { return detector_ != nullptr; }

    // Decodes QR codes in a tightly packed 8-bit grayscale
    // image (width*height bytes). Returns at most max_hits
    // hits; empty when nothing was found. Throws nothing:
    // internal OpenCV errors come back as an empty result and
    // set the sticky failed flag (see failed()).
    std::vector<WechatHit> decode(const unsigned char* gray,
                                  int width, int height,
                                  int max_hits);

    bool failed() const { return failed_; }

private:
    struct Impl;
    Impl* impl_;
    void* detector_;  // cv::wechat_qrcode::WeChatQRCode*
    bool failed_;
};

}  // namespace tuxunqr
