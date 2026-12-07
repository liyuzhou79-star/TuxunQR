package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.292 — M3E twenty-sixth version, encryption-and-decryption
 * deep re-check. First version of the tenth M3E batch.
 *
 * Pins the one thing this version does: the encryption and
 * decryption faces are re-checked item by item — the TXE1
 * envelope, noise codes with and without a password, passwords
 * never written to disk, no unlock lockout, and the unlock card
 * and page in M3E, each read against the code — and exactly 0
 * real issues are found, so this version ships with zero
 * production changes. The source-level pins (the untouched
 * production tree, the unlock card's two style branches, the
 * create page's SECRET form inside its entrance Column) live in
 * hidden/i18n292_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table,
 * the crypto and noise-code logic, the classification and
 * auto-open gates, the password-never-persisted rule, and the
 * encryption pages' copy. The .291 nail stays at its published
 * numbers — a roll must never rewrite an old entry's own words.
 *
 * Fourteenth batch (.304): >= guard (1321), non-closing version.
 */
class M3EEncryptAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog293Continuous() {
        assertEquals(305, Changelog.ENTRIES.size)
        assertEquals("1.0.304", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.304, no gaps.
        assertEquals(
            (0..304).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.303", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1273Keys() {
        // 1269 (v1.0.291) + 4 new v1.0.292 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.304): >= guard (1321), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1321)
    }

    @Test
    fun entry292RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.292" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十六版：加密与解密深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("本版零生产改动：六面约 60 项"))
        assertTrue(simpSections[0].lines[2].startsWith("除更新记录、译表与测试外零改动："))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 293 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-sixth version"))
        assertTrue(enSections[0].lines[1].startsWith("Zero production changes in this version"))
        assertTrue(enSections[0].lines[2].startsWith("Nothing changes apart from the update history"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 293 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.292 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry292ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.292" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.292" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry291RenderingNailUnchanged() {
        // The v1.0.291 nail stays at its published numbers
        // (292 / 1269 / 2028) — a roll must never rewrite an old
        // entry's own words. Tenth-batch nails start here: the
        // .292 numbers (293 / 1273 / 2034) are pinned below, and
        // .293 and .294 extend this test with their own numbers.
        val entry291 = Changelog.ENTRIES.first { it.version == "1.0.291" }
        val line291 = entry291.sections[0].lines[3]
        assertTrue(line291.startsWith("更新記錄 1.0.0 至本版共 292 條"))
        assertTrue(line291.contains("譯表 1269 條"))
        assertTrue(line291.contains("全量測試 2028 例"))
        assertTrue(entry291.sections[0].lines[0].startsWith("M3E 第二十五版"))
        val entry292 = Changelog.ENTRIES.first { it.version == "1.0.292" }
        val line292 = entry292.sections[0].lines[3]
        assertTrue(line292.startsWith("更新記錄 1.0.0 至本版共 293 條"))
        assertTrue(line292.contains("譯表 1273 條"))
        assertTrue(line292.contains("全量測試 2034 例"))
    }

    @Test
    fun encryptLogicAndCopyKeys() {
        // ---- the envelope core: AES-256-GCM + PBKDF2 x120,000 ----
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals("TXE1:", SecretEnvelope.PREFIX)
        // Envelope overhead is 45 bytes (29-byte header + 16-byte
        // GCM tag), so 244 bytes of plaintext is exactly the
        // biggest noise grid's 289-byte payload.
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(391, SecretEnvelope.envelopeLength(244))
        val envelope = SecretEnvelope.encrypt("hello 秘密 123", "pw 密碼")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals("hello 秘密 123", SecretEnvelope.decrypt(envelope, "pw 密碼"))
        // A wrong password and a tampered payload both fail, and
        // look exactly alike (GCM authentication).
        assertNull(SecretEnvelope.decrypt(envelope, "wrong"))
        val mid = envelope.length / 2
        val flipped = envelope.substring(0, mid) +
            (if (envelope[mid] == 'A') 'B' else 'A') +
            envelope.substring(mid + 1)
        assertNull(SecretEnvelope.decrypt(flipped, "pw 密碼"))
        assertFalse(SecretEnvelope.isEnvelope("plain text"))
        assertFalse(SecretEnvelope.isEnvelope("TXE1"))
        assertEquals("", SecretEnvelope.decrypt(SecretEnvelope.encrypt("", "pw"), "pw"))

        // ---- the noise code: five capacity tiers, RS 25% + CRC ----
        assertEquals(listOf(25, 33, 41, 49, 57), NoiseCode.GRID_SIZES)
        assertEquals(46, NoiseCode.maxPayload(25))
        assertEquals(89, NoiseCode.maxPayload(33))
        assertEquals(143, NoiseCode.maxPayload(41))
        assertEquals(210, NoiseCode.maxPayload(49))
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(57, NoiseCode.gridSizeFor(289))
        assertNull(NoiseCode.gridSizeFor(290))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        // One full-capacity payload per grid, pixels round trip.
        for (n in NoiseCode.GRID_SIZES) {
            val payload = ByteArray(NoiseCode.maxPayload(n)) { (it * 7 % 251).toByte() }
            val grid = NoiseCode.encode(payload, false)
            assertNotNull("encode grid $n", grid)
            val (px, side) = NoiseCode.renderToPixels(grid!!, 12)
            val decoded = NoiseCode.decodeFromPixels(px, side, side)
            assertNotNull("decode grid $n", decoded)
            assertTrue(payload.contentEquals(decoded!!.payload))
            assertEquals(false, decoded.encrypted)
            assertEquals(n, decoded.gridSize)
        }
        // The encrypted form at the 244-byte boundary: the
        // envelope bytes ride the biggest grid, decode back to
        // envelope text, and decrypt to the original plaintext.
        val plain244 = "a".repeat(244)
        val envBytes = SecretEnvelope.encryptToBytes(plain244, "pw")
        assertEquals(289, envBytes.size)
        val grid57 = NoiseCode.encode(envBytes, true)
        assertNotNull(grid57)
        val (px57, side57) = NoiseCode.renderToPixels(grid57!!, 12)
        val decoded57 = NoiseCode.decodeFromPixels(px57, side57, side57)
        assertNotNull(decoded57)
        assertEquals(true, decoded57!!.encrypted)
        assertTrue(decoded57.toText().startsWith("TXE1:"))
        assertEquals(plain244, SecretEnvelope.decrypt(decoded57.toText(), "pw"))
        // The plain form decodes straight back to its own text.
        val (rawBytes, rawEncrypted) =
            NoiseCode.payloadBytesFor("hello 噪點") ?: error("payloadBytesFor")
        assertEquals(false, rawEncrypted)
        val rawGrid = NoiseCode.encode(rawBytes, false)
        assertNotNull(rawGrid)
        val (rawPx, rawSide) = NoiseCode.renderToPixels(rawGrid!!, 12)
        val rawDecoded = NoiseCode.decodeFromPixels(rawPx, rawSide, rawSide)
        assertNotNull(rawDecoded)
        assertEquals("hello 噪點", rawDecoded!!.toText())

        // ---- classification: the envelope claims first ----
        val content = classifyContent(envelope, "QR_CODE")
        assertTrue("envelope must classify Encrypted", content is ScanContent.Encrypted)
        assertTrue(classifyContent("https://example.com", "QR_CODE") is ScanContent.Url)
        // The decrypted plaintext never auto-opens: an envelope
        // is not a Url, and a payment Url is excluded too.
        assertFalse(shouldAutoOpenUrl(envelope, content))
        assertTrue(
            shouldAutoOpenUrl(
                "https://example.com",
                ScanContent.Url("https://example.com", "https://example.com")
            )
        )
        assertFalse(
            shouldAutoOpenUrl(
                "https://qr.alipay.com/fkx1234567890abcdef",
                ScanContent.Url(
                    "https://qr.alipay.com/fkx1234567890abcdef",
                    "https://qr.alipay.com/fkx1234567890abcdef"
                )
            )
        )
        assertEquals(PaymentCodeLogic.Kind.ALIPAY, PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef"))
        assertEquals(PaymentCodeLogic.Kind.WECHAT, PaymentCodeLogic.detect("wxp://f2f0abc123def456"))

        // ---- the password never lands on disk ----
        val draftJson = CreateDraft().toJson()
        for (field in listOf("secretText", "secretPassword", "secretFormNoise", "secretNoiseEncrypt")) {
            assertFalse("draft JSON carries $field", field in draftJson)
        }
        assertEquals(CreateDraft(), CreateDraft.fromJson(draftJson))
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertTrue("no backup key may hold a secret",
            SettingsStore.KNOWN_KEYS.none { "secret" in it || "password" in it.lowercase() })

        // ---- no unlock lockout: wrong passwords never latch ----
        repeat(3) {
            assertNull(SecretEnvelope.decrypt(envelope, "wrong-$it"))
        }
        assertEquals("hello 秘密 123", SecretEnvelope.decrypt(envelope, "pw 密碼"))

        // ---- unlock card copy, read off the table, not from memory ----
        assertEquals("这段内容加了密", tr("這段內容加了密", simp))
        assertEquals("This content is encrypted", tr("這段內容加了密", en))
        assertEquals("任何扫码 App 扫到它都只能看到一串密文，", tr("任何掃碼 App 掃到它都只能看到一串密文，", simp))
        assertEquals("Any scanner app that reads it will only see a string of ciphertext,", tr("任何掃碼 App 掃到它都只能看到一串密文，", en))
        assertEquals("解不开：密码不对，或者内容不完整、被改过", tr("解不開：密碼不對，或者內容不完整、被改過", simp))
        assertEquals("Couldn't unlock: wrong password, or the content is incomplete or has been changed", tr("解不開：密碼不對，或者內容不完整、被改過", en))
        assertEquals("——这两种情况看起来一样，没法分辨。", tr("——這兩種情況看起來一樣，沒法分辨。", simp))
        assertEquals("— the two cases look identical, so there's no way to tell them apart.", tr("——這兩種情況看起來一樣，沒法分辨。", en))
        assertEquals("密码不会被保存：关掉这个页面，下次打开这条", tr("密碼不會被保存：關掉這個頁面，下次打開這條", simp))
        assertEquals("The password isn't saved: once you leave this page, opening this entry again will ask for it", tr("密碼不會被保存：關掉這個頁面，下次打開這條", en))
        assertEquals("记录还要再输一次。", tr("記錄還要再輸一次。", simp))
        assertEquals("You'll need to enter it again for this entry.", tr("記錄還要再輸一次。", en))
        assertEquals("已解开：下面是明文，复制或分享出去就不再受密码保护", tr("已解開：下面是明文，複製或分享出去就不再受密碼保護", simp))
        assertEquals("Unlocked: the plaintext is below. Once you copy or share it, it's no longer password-protected.", tr("已解開：下面是明文，複製或分享出去就不再受密碼保護", en))
        assertEquals("加密内容", tr("加密內容", simp))
        assertEquals("Encrypted content", tr("加密內容", en))
        assertEquals("解开", tr("解開", simp))
        assertEquals("Unlock", tr("解開", en))
        assertEquals("密码", tr("密碼", simp))
        assertEquals("Password", tr("密碼", en))

        // ---- create-page SECRET copy: three branches, read off the table ----
        assertEquals("生成的是普通 QR：任何 App ", tr("生成的是普通 QR：任何 App ", simp))
        assertEquals("This makes a normal QR code: any app ", tr("生成的是普通 QR：任何 App ", en))
        assertEquals("都能扫，但看到的只是", tr("都能掃，但看到的只是", simp))
        assertEquals("can scan it, but all they'll see is", tr("都能掃，但看到的只是", en))
        assertEquals("一串密文，只有知道密码", tr("一串密文，只有知道密碼", simp))
        assertEquals("a string of ciphertext — only someone who knows the password", tr("一串密文，只有知道密碼", en))
        assertEquals("的人能解开。密码和内容", tr("的人能解開。密碼和內容", simp))
        assertEquals("can open it. The password and content", tr("的人能解開。密碼和內容", en))
        assertEquals("不会存进草稿或模板。", tr("不會存進草稿或模板。", simp))
        assertEquals("are never saved into drafts or templates.", tr("不會存進草稿或模板。", en))
        assertEquals("噪点码没有定位角，整幅是", tr("噪點碼沒有定位角，整幅是", simp))
        assertEquals("A noise code has no finder patterns — the whole picture is", tr("噪點碼沒有定位角，整幅是", en))
        assertEquals("噪点样方块：别的扫码 ", tr("噪點樣方塊：別的掃碼 ", simp))
        assertEquals("noise-like squares, and other scanner apps", tr("噪點樣方塊：別的掃碼 ", en))
        assertEquals("App 认不出这是码，只有", tr("App 認不出這是碼，只有", simp))
        assertEquals("can't even tell it's a code. Only", tr("App 認不出這是碼，只有", en))
        assertEquals("本 App 能读，读出后一样", tr("本 App 能讀，讀出後一樣", simp))
        assertEquals("this app can read it, and it still", tr("本 App 能讀，讀出後一樣", en))
        assertEquals("要输密码。噪点码装得下", tr("要輸密碼。噪點碼裝得下", simp))
        assertEquals("needs the password. A noise code holds", tr("要輸密碼。噪點碼裝得下", en))
        assertEquals("的内容不多（最多约 ", tr("的內容不多（最多約 ", simp))
        assertEquals("much less content (at most about ", tr("的內容不多（最多約 ", en))
        assertEquals("244 个英文字节的明文）。", tr("244 個英文字節的明文）。", simp))
        assertEquals("244 bytes of plain English text).", tr("244 個英文字節的明文）。", en))
        assertEquals("噪点码不加密只有伪装、", tr("噪點碼不加密只有偽裝、", simp))
        assertEquals("A noise code without encryption is only camouflage —", tr("噪點碼不加密只有偽裝、", en))
        assertEquals("没有真加密：拿到本 ", tr("沒有真加密：拿到本 ", simp))
        assertEquals("there's no real encryption: anyone with", tr("沒有真加密：拿到本 ", en))
        assertEquals("App 的人扫了就能直接", tr("App 的人掃了就能直接", simp))
        assertEquals("this app can scan it and read", tr("App 的人掃了就能直接", en))
        assertEquals("看内容，别拿它当保险箱。", tr("看內容，別拿它當保險箱。", simp))
        assertEquals("the content straight away. Don't treat it as a safe.", tr("看內容，別拿它當保險箱。", en))
        assertEquals("加密文字不存模板：内容和密码都不落盘", tr("加密文字不存模板：內容和密碼都不落盤", simp))
        assertEquals("Encrypted text is never saved to a template — neither the content nor the password is stored", tr("加密文字不存模板：內容和密碼都不落盤", en))
        assertEquals("要加密的内容", tr("要加密的內容", simp))
        assertEquals("Content to encrypt", tr("要加密的內容", en))
        assertEquals("要藏起来的内容", tr("要藏起來的內容", simp))
        assertEquals("Content to hide", tr("要藏起來的內容", en))
        assertEquals("普通 QR", tr("普通 QR", simp))
        assertEquals("Plain QR", tr("普通 QR", en))
        assertEquals("噪点码", tr("噪點碼", simp))
        assertEquals("Noise code", tr("噪點碼", en))
        assertEquals("加密（需要密码）", tr("加密（需要密碼）", simp))
        assertEquals("Encrypted (needs a password)", tr("加密（需要密碼）", en))

        // ---- the camouflage wording in the guide and the FAQ ----
        assertEquals("在「加密文字」里选：整幅图是黑白噪点、没有定位角，别的 App 认不出是码；带密码是真加密，不带密码只有伪装", tr("在「加密文字」裡選：整幅圖是黑白噪點、沒有定位角，別的 App 認不出是碼；帶密碼是真加密，不帶密碼只有偽裝", simp))
        assertEquals("Pick it under \"Encrypted text\": the whole picture is black-and-white noise with no finder patterns, so other apps cannot tell it is a code. With a password it is real encryption; without one it is only a disguise", tr("在「加密文字」裡選：整幅圖是黑白噪點、沒有定位角，別的 App 認不出是碼；帶密碼是真加密，不帶密碼只有偽裝", en))
        assertEquals("扫到的内容以 TXE1 开头、要输密码，解不开怎么办？", tr("掃到的內容以 TXE1 開頭、要輸密碼，解不開怎麼辦？", simp))
        assertEquals("Scanned content starts with TXE1 and asks for a password — what if it will not unlock?", tr("掃到的內容以 TXE1 開頭、要輸密碼，解不開怎麼辦？", en))
    }
}
