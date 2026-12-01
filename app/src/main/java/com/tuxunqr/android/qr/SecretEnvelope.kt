package com.tuxunqr.android.qr

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-encrypted content envelopes (v1.0.107) — the shared
 * crypto core of the three encrypted-code forms. The format is
 * public on purpose (docs/ENCRYPTED_FORMAT.md in the repo): the
 * password is the only secret, exactly like a locked box whose
 * blueprint anyone may read.
 *
 * Binary layout: version(1) ‖ salt(16) ‖ nonce(12) ‖ AES-GCM
 * ciphertext with its 16-byte tag appended. Text form: the
 * prefix "TXE1:" plus Base64URL (no padding) of those bytes.
 * The key is PBKDF2-HMAC-SHA256(password, salt, [ITERATIONS],
 * 256 bits). A wrong password and a tampered payload are
 * indistinguishable under GCM — [decrypt] returns null for both
 * and the UI says so honestly.
 */
object SecretEnvelope {

    const val PREFIX = "TXE1:"

    /** PBKDF2 rounds; ~0.1s class on a phone, measured in tests. */
    const val ITERATIONS = 120_000

    private const val VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val NONCE_LEN = 12
    private const val TAG_BITS = 128
    private const val HEADER_LEN = 1 + SALT_LEN + NONCE_LEN

    fun isEnvelope(text: String): Boolean = text.startsWith(PREFIX)

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(
            password.toCharArray(), salt, ITERATIONS, 256
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    /** The binary envelope for [plaintext] (see the layout in
     *  the class doc); the noise-code form carries these bytes
     *  directly instead of the text form. */
    fun encryptToBytes(
        plaintext: String,
        password: String,
        random: SecureRandom = SecureRandom()
    ): ByteArray {
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val nonce = ByteArray(NONCE_LEN).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            deriveKey(password, salt),
            GCMParameterSpec(TAG_BITS, nonce)
        )
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val bytes = ByteArray(HEADER_LEN + ct.size)
        bytes[0] = VERSION
        salt.copyInto(bytes, 1)
        nonce.copyInto(bytes, 1 + SALT_LEN)
        ct.copyInto(bytes, HEADER_LEN)
        return bytes
    }

    /** Text form of a binary envelope (the TXE1: string). */
    fun bytesToText(bytes: ByteArray): String =
        PREFIX + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(bytes)

    /** Binary form of a text envelope; null when malformed. */
    fun textToBytes(envelope: String): ByteArray? {
        if (!isEnvelope(envelope)) return null
        val bytes = try {
            Base64.getUrlDecoder().decode(envelope.substring(PREFIX.length))
        } catch (e: Exception) {
            return null
        }
        return bytes.takeIf {
            it.size > HEADER_LEN && it[0] == VERSION
        }
    }

    /** Decrypt a binary envelope; null on any failure. */
    fun decryptBytes(bytes: ByteArray, password: String): String? {
        if (bytes.size <= HEADER_LEN || bytes[0] != VERSION) return null
        val salt = bytes.copyOfRange(1, 1 + SALT_LEN)
        val nonce = bytes.copyOfRange(1 + SALT_LEN, HEADER_LEN)
        val ct = bytes.copyOfRange(HEADER_LEN, bytes.size)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                deriveKey(password, salt),
                GCMParameterSpec(TAG_BITS, nonce)
            )
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt; a fresh salt and nonce per call, so two envelopes
     *  of the same text never look alike. */
    fun encrypt(
        plaintext: String,
        password: String,
        random: SecureRandom = SecureRandom()
    ): String = bytesToText(encryptToBytes(plaintext, password, random))

    /** The plaintext, or null when the password is wrong, the
     *  envelope is malformed, or the payload was tampered with. */
    fun decrypt(envelope: String, password: String): String? {
        val bytes = textToBytes(envelope) ?: return null
        return decryptBytes(bytes, password)
    }

    /** Exact binary envelope length for a plaintext of
     *  [plaintextUtf8Bytes] UTF-8 bytes (the noise form's
     *  capacity arithmetic). */
    fun binaryLength(plaintextUtf8Bytes: Int): Int =
        HEADER_LEN + plaintextUtf8Bytes + TAG_BITS / 8

    /**
     * Exact envelope length (chars) for a plaintext of
     * [plaintextUtf8Bytes] UTF-8 bytes — lets the create page run
     * its capacity estimate without actually encrypting on every
     * keystroke.
     */
    fun envelopeLength(plaintextUtf8Bytes: Int): Int {
        val total = HEADER_LEN + plaintextUtf8Bytes + TAG_BITS / 8
        val b64 = (total * 8 + 5) / 6
        return PREFIX.length + b64
    }
}
