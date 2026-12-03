package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * GS1 prefix lookup for product barcodes (v1.0.36): the first
 * three digits of an EAN-13 / EAN-8 / UPC-A number say which GS1
 * member organisation issued the company number — the barcode's
 * place of registration. That is NOT where the product was made,
 * and the UI wording says 註冊地 (registration place) on purpose.
 *
 * The range table below is transcribed from GS1's published
 * Company Prefix list (gs1.org/standards/id-keys/company-prefix).
 * Prefixes the list leaves reserved, the restricted-circulation
 * ranges (020–029 / 040–049 / 200–299, in-store numbers), coupon
 * and refund ranges, and the global-office / demonstration
 * ranges all return null: the UI then shows nothing extra.
 *
 * Bookland and serials are not places, so they come back from
 * [specialKind] instead: 978 / 979 are ISBN books (9790… is
 * ISMN sheet music) and 977 is ISSN serial publications.
 *
 * Pure JVM, one implementation; the result page and the history
 * rows only render what this returns.
 */
object Gs1Prefix {

    /** Registration place name for a product barcode, or null. */
    fun registrationPlace(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? {
        val prefix = prefixOf(format, content) ?: return null
        if (prefix in 977..979) return null // special kinds, not places
        return placeFor(prefix)?.let { tr(it, language) }
    }

    /** Book / serial kind label for the 977–979 ranges, or null. */
    fun specialKind(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? {
        val digits = normalizedDigits(format, content) ?: return null
        val prefix = digits.substring(0, 3).toInt()
        val kind = when {
            prefix == 977 -> "期刊（ISSN）"
            prefix == 978 -> "圖書（ISBN）"
            prefix == 979 && digits.startsWith("9790") -> "樂譜（ISMN）"
            prefix == 979 -> "圖書（ISBN）"
            else -> null
        }
        return kind?.let { tr(it, language) }
    }

    /** History-row suffix: "註冊地 中國" / "圖書（ISBN）", or null. */
    fun historySuffix(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? {
        registrationPlace(format, content, language)?.let {
            return tr("註冊地 %s", language).format(it)
        }
        return specialKind(format, content, language)
    }

    /**
     * The 3-digit GS1 prefix of a supported product barcode, or
     * null when the format is not a product symbology, the
     * content is not all digits, or the length does not match.
     * UPC-A numbers carry an implied leading zero (GS1's own
     * rule for 12-digit GTINs), so their prefix is "0" + the
     * first two digits.
     */
    private fun prefixOf(format: String?, content: String): Int? =
        normalizedDigits(format, content)?.substring(0, 3)?.toInt()

    private fun normalizedDigits(format: String?, content: String): String? {
        val digits = content.trim()
        if (digits.isEmpty() || !digits.all { it.isDigit() }) return null
        return when (format) {
            "EAN_13" -> digits.takeIf { it.length == 13 }
            "EAN_8" -> digits.takeIf { it.length == 8 }
            "UPC_A" -> if (digits.length == 12) "0$digits" else null
            else -> null
        }
    }

    /** GS1 member-organisation place for one 3-digit prefix. */
    private fun placeFor(prefix: Int): String? = when (prefix) {
        in 0..19 -> "美國"
        in 30..39 -> "美國"
        in 60..139 -> "美國"
        in 300..379 -> "法國"
        380 -> "保加利亞"
        381 -> "科索沃"
        383 -> "斯洛文尼亞"
        385 -> "克羅地亞"
        387 -> "波斯尼亞和黑塞哥維那"
        389 -> "黑山"
        in 400..440 -> "德國"
        in 450..459 -> "日本"
        in 460..469 -> "俄羅斯"
        470 -> "吉爾吉斯斯坦"
        471 -> "台灣"
        474 -> "愛沙尼亞"
        475 -> "拉脫維亞"
        476 -> "阿塞拜疆"
        477 -> "立陶宛"
        478 -> "烏茲別克斯坦"
        479 -> "斯里蘭卡"
        480 -> "菲律賓"
        481 -> "白俄羅斯"
        482 -> "烏克蘭"
        483 -> "土庫曼斯坦"
        484 -> "摩爾多瓦"
        485 -> "亞美尼亞"
        486 -> "格魯吉亞"
        487 -> "哈薩克斯坦"
        488 -> "塔吉克斯坦"
        489 -> "香港"
        in 490..499 -> "日本"
        in 500..509 -> "英國"
        in 520..521 -> "希臘"
        528 -> "黎巴嫩"
        529 -> "塞浦路斯"
        530 -> "阿爾巴尼亞"
        531 -> "北馬其頓"
        535 -> "馬耳他"
        539 -> "愛爾蘭"
        in 540..549 -> "比利時及盧森堡"
        560 -> "葡萄牙"
        569 -> "冰島"
        in 570..579 -> "丹麥"
        590 -> "波蘭"
        594 -> "羅馬尼亞"
        599 -> "匈牙利"
        in 600..601 -> "南非"
        603 -> "加納"
        604 -> "塞內加爾"
        605 -> "烏干達"
        606 -> "安哥拉"
        607 -> "阿曼"
        608 -> "巴林"
        609 -> "毛里求斯"
        611 -> "摩洛哥"
        613 -> "阿爾及利亞"
        615 -> "尼日利亞"
        616 -> "肯尼亞"
        617 -> "喀麥隆"
        618 -> "科特迪瓦"
        619 -> "突尼斯"
        620 -> "坦桑尼亞"
        621 -> "敘利亞"
        622 -> "埃及"
        624 -> "利比亞"
        625 -> "約旦"
        626 -> "伊朗"
        627 -> "科威特"
        628 -> "沙特阿拉伯"
        629 -> "阿聯酋"
        630 -> "卡塔爾"
        631 -> "納米比亞"
        632 -> "盧旺達"
        in 640..649 -> "芬蘭"
        in 680..681 -> "中國"
        in 690..699 -> "中國"
        in 700..709 -> "挪威"
        729 -> "以色列"
        in 730..739 -> "瑞典"
        740 -> "危地馬拉"
        741 -> "薩爾瓦多"
        742 -> "洪都拉斯"
        743 -> "尼加拉瓜"
        744 -> "哥斯達黎加"
        745 -> "巴拿馬"
        746 -> "多米尼加"
        750 -> "墨西哥"
        in 754..755 -> "加拿大"
        759 -> "委內瑞拉"
        in 760..769 -> "瑞士"
        in 770..771 -> "哥倫比亞"
        773 -> "烏拉圭"
        775 -> "秘魯"
        777 -> "玻利維亞"
        in 778..779 -> "阿根廷"
        780 -> "智利"
        784 -> "巴拉圭"
        786 -> "厄瓜多爾"
        in 789..790 -> "巴西"
        in 800..839 -> "意大利"
        in 840..849 -> "西班牙"
        850 -> "古巴"
        858 -> "斯洛伐克"
        859 -> "捷克"
        860 -> "塞爾維亞"
        865 -> "蒙古"
        867 -> "朝鮮"
        in 868..869 -> "土耳其"
        in 870..879 -> "荷蘭"
        in 880..881 -> "韓國"
        883 -> "緬甸"
        884 -> "柬埔寨"
        885 -> "泰國"
        887 -> "老撾"
        888 -> "新加坡"
        890 -> "印度"
        893 -> "越南"
        896 -> "巴基斯坦"
        899 -> "印度尼西亞"
        in 900..919 -> "奧地利"
        in 930..939 -> "澳大利亞"
        in 940..949 -> "新西蘭"
        955 -> "馬來西亞"
        958 -> "澳門"
        else -> null
    }
}
