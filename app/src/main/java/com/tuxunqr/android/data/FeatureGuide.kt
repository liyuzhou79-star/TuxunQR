package com.tuxunqr.android.data

/**
 * The feature guide shown from the More page: every major
 * feature in the app, grouped, one plain-language line each.
 * Maintained in exactly one place (here) so the guide can never
 * drift into listing things the app does not have; the page
 * only renders this list.
 *
 * [GuideEntry.target] is a navigation key for features that
 * have their own page ("scan" / "create" / "history" /
 * "settings" / "themes" / "about"); features without a page
 * of their own get null and render as plain information rows.
 */
data class GuideEntry(
    val title: String,
    val blurb: String,
    val target: String? = null
)

data class GuideGroup(
    val title: String,
    val entries: List<GuideEntry>
)

object FeatureGuide {

    const val TARGET_SCAN = "scan"
    const val TARGET_CREATE = "create"
    const val TARGET_HISTORY = "history"
    const val TARGET_SETTINGS = "settings"
    const val TARGET_THEMES = "themes"
    const val TARGET_ABOUT = "about"

    /** Every navigation key the guide is allowed to point at. */
    val TARGETS = setOf(
        TARGET_SCAN, TARGET_CREATE, TARGET_HISTORY,
        TARGET_SETTINGS, TARGET_THEMES, TARGET_ABOUT
    )

    val GROUPS: List<GuideGroup> = listOf(
        GuideGroup(
            "掃描",
            listOf(
                GuideEntry(
                    "相機實時掃描",
                    "對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "定格確認",
                    "掃到先定格畫面、碼上打標記，點確認才打開；一幅畫面有幾個碼，點哪個選哪個",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "支付碼識別",
                    "掃到微信、支付寶或雲閃付收款碼會標明是哪家的，點一下打開對應 App；想掃到自動打開，去設置裡開",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "藥品與醫療標識識別",
                    "掃到藥品包裝上的 20 位追溯碼、或醫療器械的 GS1 唯一標識（UDI），會標明類型，UDI 還會拆出產品編號、批號、有效期；只能辨識格式，查不了真偽",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "登錄授權碼說明",
                    "掃到微信、QQ、Discord、Telegram、嗶哩嗶哩、米哈遊、WhatsApp、Steam、網易雲音樂的登錄授權碼，會打開專門的說明頁，講清為什麼要在官方 App 裡確認；裝了對應 App 的，頁上還能直接打開它",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "TuxunChat 好友碼",
                    "掃到 TuxunChat 的加好友碼會直接跳進 TuxunChat；沒裝 TuxunChat 就照常顯示原文。從歷史裡重開不會自動跳",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "連續掃描",
                    "一次掃很多個，自動去重收集成一批，還能導出這一批",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "相冊導入",
                    "選一張或多張相冊圖片來識別，圖裡的碼也能讀",
                    TARGET_SCAN
                ),
                GuideEntry(
                    "分享圖片識別",
                    "在別的 App 裡把圖片分享給 TuxunQR，就能直接識別"
                ),
                GuideEntry(
                    "剪貼板圖片識別",
                    "複製了帶碼的圖片時，主頁點一下就能識別"
                ),
                GuideEntry(
                    "暗光輔助",
                    "太暗時會提示開手電筒，也能在設置裡改成自動開燈",
                    TARGET_SCAN
                )
            )
        ),
        GuideGroup(
            "製作",
            listOf(
                GuideEntry(
                    "十一種內容製作",
                    "文字、網址、WiFi、名片、電話、郵箱、短信、位置、日曆事件、條碼和加密文字都能做成碼",
                    TARGET_CREATE
                ),
                GuideEntry(
                    "噪點碼",
                    "在「加密文字」裡選：整幅圖是黑白噪點、沒有定位角，別的 App 認不出是碼；帶密碼是真加密，不帶密碼只有偽裝",
                    TARGET_CREATE
                ),
                GuideEntry(
                    "批量生成",
                    "每行一個內容，一次生成最多 50 個，還能一鍵全部保存",
                    TARGET_CREATE
                ),
                GuideEntry(
                    "常用模板",
                    "常做的內容存成模板，點一下整張表單直接套用",
                    TARGET_CREATE
                ),
                GuideEntry(
                    "碼圖外觀",
                    "能換前景色、選糾錯等級、加中心圖標，保存尺寸也能選；一維條碼的高度有矮、標準、高三檔",
                    TARGET_CREATE
                )
            )
        ),
        GuideGroup(
            "歷史",
            listOf(
                GuideEntry(
                    "搜索與篩選",
                    "按關鍵詞、備註、類型、格式和時間找記錄，還能切換排序",
                    TARGET_HISTORY
                ),
                GuideEntry(
                    "收藏與多選",
                    "重要的記錄星標收藏，也能多選批量刪除、收藏、置頂，還能導出所選",
                    TARGET_HISTORY
                ),
                GuideEntry(
                    "備份與恢復",
                    "記錄、設置和模板一起存成文件，換手機也能恢復回來",
                    TARGET_HISTORY
                ),
                GuideEntry(
                    "導出記錄",
                    "把歷史或連續掃描的本批導出成 TXT 或 CSV 文件",
                    TARGET_HISTORY
                )
            )
        ),
        GuideGroup(
            "其他",
            listOf(
                GuideEntry(
                    "桌面小部件",
                    "把掃描或製作放上桌面，點一下直達，不用先開 App"
                ),
                GuideEntry(
                    "結果圖片卡",
                    "把掃描結果做成一張圖片卡，能保存也能分享給別人"
                ),
                GuideEntry(
                    "四種主題",
                    "黑白、紫、粉、藍四種主題色，隨時換，立刻生效",
                    TARGET_THEMES
                ),
                GuideEntry(
                    "設置",
                    "通用、掃描、製作、外觀、數據、權限、關於，都分好組了",
                    TARGET_SETTINGS
                ),
                GuideEntry(
                    "關於與更新記錄",
                    "每一版更新了什麼，在這裡都能翻到",
                    TARGET_ABOUT
                )
            )
        )
    )

    /** Total number of guide entries across all groups. */
    fun entryCount(): Int = GROUPS.sumOf { it.entries.size }
}
