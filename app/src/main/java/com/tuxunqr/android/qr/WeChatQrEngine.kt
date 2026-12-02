package com.tuxunqr.android.qr

import android.content.Context
import java.io.File

/**
 * The WeChat QRCode fallback engine (v1.0.167): OpenCV
 * contrib's wechat_qrcode module, built from pinned sources
 * by this project's own CI into libtuxunqr_wechat.so (see
 * docs/WECHAT_QRCODE.md for provenance). Third in line, behind
 * zxing-cpp and the Java ZXing chain, and called only when
 * both missed — it reads QR codes only, which is all the
 * upstream module does.
 *
 * Failure contract mirrors [ZxingCppEngine]: any problem (the
 * .so missing or failing to load, the model files missing, a
 * native error) latches the engine off for the rest of the
 * session and every call returns null, so the chain behaves
 * exactly like the two-engine chain of v1.0.166. A hit is an
 * ordinary [DecodedCode]: it goes through the same
 * confirmation tracker and result flow as any other hit.
 *
 * The native detector is not thread-safe and the points
 * buffer is shared, so every native call is serialised on
 * [lock]. Model files ride in assets (the CI build places
 * them there) and are copied to filesDir on first use,
 * because the native side opens them by path.
 */
object WeChatQrEngine {

    private const val MAX_RESULTS = 8
    private const val MODEL_DIR = "wechat_models/4.10.0"
    private val MODEL_FILES = listOf(
        "detect.prototxt", "detect.caffemodel",
        "sr.prototxt", "sr.caffemodel"
    )

    private val lock = Any()
    private val pointsBuffer = FloatArray(MAX_RESULTS * 8)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var ready = false

    @Volatile
    private var failed = false

    /** True until a failure latches the engine off; for
     *  diagnostics, not control flow (calls return null). */
    val available: Boolean
        get() = !failed

    /** Hands the engine an application context (used once, to
     *  reach assets and filesDir). Called from the app root;
     *  without it the engine simply never becomes ready. */
    fun attach(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    private external fun nativeInit(
        detectorPrototxt: String,
        detectorModel: String,
        superResolutionPrototxt: String,
        superResolutionModel: String
    ): Boolean

    private external fun nativeDecode(
        gray: ByteArray,
        width: Int,
        height: Int,
        pointsOut: FloatArray
    ): Array<String>?

    private fun ensureReady(): Boolean {
        if (ready) return true
        if (failed) return false
        synchronized(lock) {
            if (ready) return true
            if (failed) return false
            return try {
                System.loadLibrary("tuxunqr_wechat")
                val context = appContext
                if (context == null) {
                    failed = true
                    return false
                }
                val dir = extractModels(context)
                if (dir == null) {
                    failed = true
                    return false
                }
                val ok = nativeInit(
                    File(dir, "detect.prototxt").absolutePath,
                    File(dir, "detect.caffemodel").absolutePath,
                    File(dir, "sr.prototxt").absolutePath,
                    File(dir, "sr.caffemodel").absolutePath
                )
                if (ok) {
                    ready = true
                    true
                } else {
                    failed = true
                    false
                }
            } catch (t: Throwable) {
                failed = true
                false
            }
        }
    }

    /** Copies the four model files from assets into filesDir
     *  (first use only) and returns the directory, or null on
     *  any problem. A marker file is written last, so a
     *  half-finished copy is redone next time. */
    private fun extractModels(context: Context): File? {
        return try {
            val dir = File(context.filesDir, MODEL_DIR)
            val marker = File(dir, ".done")
            if (marker.isFile &&
                MODEL_FILES.all { File(dir, it).length() > 0L }
            ) {
                return dir
            }
            if (!dir.exists() && !dir.mkdirs()) return null
            for (name in MODEL_FILES) {
                val target = File(dir, name)
                val temp = File(dir, "$name.tmp")
                context.assets.open("wechat/$name").use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.length() <= 0L) return null
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            }
            marker.writeText("ok")
            dir
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Decodes a tightly packed grayscale image (width*height
     * bytes). Returns the first QR hit, or null on a miss —
     * and null forever once the engine has latched off.
     */
    fun decodeGray(
        gray: ByteArray,
        width: Int,
        height: Int
    ): DecodedCode? {
        if (width <= 0 || height <= 0 ||
            gray.size < width * height
        ) {
            return null
        }
        if (!ensureReady()) return null
        synchronized(lock) {
            val texts = try {
                nativeDecode(gray, width, height, pointsBuffer)
            } catch (t: Throwable) {
                failed = true
                return null
            }
            if (texts == null) {
                // Native-level failure: latch off, session-wide.
                failed = true
                return null
            }
            val index = texts.indexOfFirst { it.isNotEmpty() }
            if (index < 0) return null
            val base = index * 8
            val points = (0 until 4).map { corner ->
                pointsBuffer[base + corner * 2] to
                    pointsBuffer[base + corner * 2 + 1]
            }
            return DecodedCode(
                text = texts[index],
                format = "QR_CODE",
                points = points
            )
        }
    }
}
