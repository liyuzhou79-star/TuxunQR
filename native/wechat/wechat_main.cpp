// Desktop measurement CLI for the WeChat QRCode core
// (v1.0.167). NOT shipped: this is the bench harness that runs
// the exact wechat_core.cpp the Android JNI bridge wraps, over
// PGM (P5) grayscale images, so the engine-comparison numbers
// in docs/ENGINE_COMPARISON.md measure production code.
//
// Usage:
//   wechat_cli <model_dir> [--no-sr] <image.pgm> [more.pgm ...]
// Prints one line per image:
//   <file>\t<ms>\t<hit_count>\t<text1>\t<text2>...
// --no-sr initialises the detector without the super-resolution
// model (empty paths), for the SR on/off comparison.
#include <chrono>
#include <cstdio>
#include <cstdlib>
#include <string>
#include <vector>

#include "wechat_core.h"

namespace {

bool ReadPgm(const std::string& path, std::vector<unsigned char>* out,
             int* width, int* height) {
    FILE* f = fopen(path.c_str(), "rb");
    if (f == nullptr) return false;
    char magic[3] = {0, 0, 0};
    int maxval = 0;
    int w = 0, h = 0;
    if (fscanf(f, "%2s", magic) != 1 || magic[0] != 'P' || magic[1] != '5' ||
        fscanf(f, "%d %d %d", &w, &h, &maxval) != 3) {
        fclose(f);
        return false;
    }
    fgetc(f);  // single whitespace after maxval
    if (w <= 0 || h <= 0 || maxval <= 0 || maxval > 255) {
        fclose(f);
        return false;
    }
    out->resize(static_cast<size_t>(w) * h);
    const size_t read = fread(out->data(), 1, out->size(), f);
    fclose(f);
    if (read != out->size()) return false;
    *width = w;
    *height = h;
    return true;
}

}  // namespace

int main(int argc, char** argv) {
    if (argc < 3) {
        fprintf(stderr,
                "usage: wechat_cli <model_dir> [--no-sr] <image.pgm>...\n");
        return 2;
    }
    const std::string model_dir = argv[1];
    bool use_sr = true;
    int first_image = 2;
    if (first_image < argc && std::string(argv[first_image]) == "--no-sr") {
        use_sr = false;
        first_image++;
    }
    tuxunqr::WechatEngine engine;
    const std::string empty;
    const bool ok = engine.init(
        model_dir + "/detect.prototxt", model_dir + "/detect.caffemodel",
        use_sr ? model_dir + "/sr.prototxt" : empty,
        use_sr ? model_dir + "/sr.caffemodel" : empty);
    if (!ok) {
        fprintf(stderr, "engine init failed\n");
        return 1;
    }
    int failures = 0;
    for (int i = first_image; i < argc; i++) {
        std::vector<unsigned char> gray;
        int w = 0, h = 0;
        if (!ReadPgm(argv[i], &gray, &w, &h)) {
            printf("%s\t-1\t-1\t<unreadable>\n", argv[i]);
            failures++;
            continue;
        }
        const auto start = std::chrono::steady_clock::now();
        std::vector<tuxunqr::WechatHit> hits =
            engine.decode(gray.data(), w, h, 8);
        const auto stop = std::chrono::steady_clock::now();
        const double ms =
            std::chrono::duration<double, std::milli>(stop - start).count();
        printf("%s\t%.1f\t%zu", argv[i], ms, hits.size());
        for (const auto& hit : hits) {
            printf("\t%s", hit.text.c_str());
        }
        printf("\n");
        fflush(stdout);
    }
    return failures == 0 ? 0 : 1;
}
