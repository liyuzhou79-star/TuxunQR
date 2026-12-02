#include "wechat_core.h"

#include <opencv2/core.hpp>
#include <opencv2/wechat_qrcode.hpp>

namespace tuxunqr {

struct WechatEngine::Impl {
    // Nothing extra yet; the detector pointer lives on the
    // engine itself so the header stays OpenCV-free.
};

WechatEngine::WechatEngine() : impl_(nullptr), detector_(nullptr), failed_(false) {}

WechatEngine::~WechatEngine() {
    delete static_cast<cv::wechat_qrcode::WeChatQRCode*>(detector_);
}

bool WechatEngine::init(const std::string& detector_prototxt,
                        const std::string& detector_model,
                        const std::string& super_resolution_prototxt,
                        const std::string& super_resolution_model) {
    if (detector_ != nullptr) return true;
    try {
        auto* detector = new cv::wechat_qrcode::WeChatQRCode(
            detector_prototxt, detector_model,
            super_resolution_prototxt, super_resolution_model);
        detector_ = detector;
        return true;
    } catch (...) {
        failed_ = true;
        detector_ = nullptr;
        return false;
    }
}

std::vector<WechatHit> WechatEngine::decode(const unsigned char* gray,
                                            int width, int height,
                                            int max_hits) {
    std::vector<WechatHit> out;
    if (detector_ == nullptr || gray == nullptr ||
        width <= 0 || height <= 0 || max_hits <= 0) {
        return out;
    }
    try {
        cv::Mat image(height, width, CV_8UC1,
                      const_cast<unsigned char*>(gray));
        auto* detector =
            static_cast<cv::wechat_qrcode::WeChatQRCode*>(detector_);
        // The points出口 must be vector<Mat>: passing a
        // vector<vector<Point2f>> makes the module's internal
        // points.assign() throw AFTER a successful decode,
        // which would discard real hits (measured during the
        // v1.0.167 bring-up: raw API hit, wrapper missed).
        std::vector<cv::Mat> corners;
        std::vector<std::string> texts =
            detector->detectAndDecode(image, corners);
        const size_t count =
            std::min(texts.size(), static_cast<size_t>(max_hits));
        out.reserve(count);
        for (size_t i = 0; i < count; i++) {
            if (texts[i].empty()) continue;
            WechatHit hit;
            hit.text = texts[i];
            for (int k = 0; k < 8; k++) hit.points[k] = 0.f;
            if (i < corners.size() && corners[i].rows == 4 &&
                corners[i].cols == 1 &&
                corners[i].type() == CV_32FC2) {
                for (int c = 0; c < 4; c++) {
                    const cv::Point2f p = corners[i].at<cv::Point2f>(c);
                    hit.points[c * 2] = p.x;
                    hit.points[c * 2 + 1] = p.y;
                }
            }
            out.push_back(hit);
        }
    } catch (...) {
        failed_ = true;
        out.clear();
    }
    return out;
}

}  // namespace tuxunqr
