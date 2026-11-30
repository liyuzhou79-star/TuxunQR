package com.tuxunqr.android.data

/** One headed group of changelog lines inside a version entry. */
data class ChangelogSection(val title: String, val lines: List<String>)

/** One version's changelog, as shown on the About page. */
data class ChangelogEntry(val version: String, val sections: List<ChangelogSection>)

/**
 * The full in-app changelog, newest first. Wording follows each
 * version's published release notes (user-facing wording only —
 * no install boilerplate). A new release adds its entry at the
 * top; the About page renders the first entry as the current
 * version's card and the rest as collapsible older versions.
 */
object Changelog {

    private fun section(title: String, vararg lines: String) =
        ChangelogSection(title, lines.toList())

    private fun entry(version: String, vararg sections: ChangelogSection) =
        ChangelogEntry(version, sections.toList())

    val ENTRIES: List<ChangelogEntry> = listOf(
        entry(
            "1.0.22",
            section(
                "製作",
                "製作頁的表單會即時提醒了：網址不用自己寫 https://、WiFi 密碼位數不對、電話和郵箱格式不對，填的時候就標出來，不用等點了生成才發現"
            )
        ),
        entry(
            "1.0.21",
            section(
                "歷史",
                "歷史記錄能長按了：長按一條記錄會彈出菜單，打開、複製、分享、收藏、刪除都能一步到位；自己製作的記錄還多一項「再做一個」"
            )
        ),
        entry(
            "1.0.20",
            section(
                "檢查與修復",
                "本版沒有新功能，做了一輪全面檢查：設置和備份逐項對上、每一版的更新記錄逐版對齊，確保沒有遺漏",
                "修了黑白主題下掃描取景框框線太暗、對著深色東西掃時幾乎看不清的問題，現在框線會自動換成白色"
            )
        ),
        entry(
            "1.0.19",
            section(
                "新功能",
                "碼圖能點開全屏放大看：雙指捏合縮放、拖動查看、雙擊恢復，製作頁、批量結果、查看頁和結果頁的同款碼都行",
                "上面這些地方都加了「打印」：走系統打印把碼圖打到紙上，不用先存成圖片再找 App 打"
            )
        ),
        entry(
            "1.0.18",
            section(
                "掃描",
                "設置 → 掃描新增「掃描時保持屏幕常亮」（默認開）：在掃描頁對著碼找角度時屏幕不會自動熄滅，離開掃描頁就恢復正常"
            )
        ),
        entry(
            "1.0.17",
            section(
                "新功能",
                "新增桌面小部件：1×1 的掃描快捷和 2×1 的掃描／製作雙按鈕，黑底白字跟 App 圖標一個風格，放在桌面上點一下就直達，不用先打開 App 找入口"
            )
        ),
        entry(
            "1.0.16",
            section(
                "新功能",
                "備份升級成全量備份：歷史記錄之外，主題、掃描習慣這些設置和常用模板也一起存進備份文件，換手機或重裝後恢復一次就全回來，設置當場生效",
                "以前的歷史備份文件照樣能恢復，只是設置和模板不會被動到"
            )
        ),
        entry(
            "1.0.15",
            section(
                "新功能",
                "結果頁新增「生成同款碼」：掃到的內容能當場重新生成一張一樣的碼（QR 還是 QR，條碼還是原來的條碼），能保存到下載目錄，也能直接分享給別人掃"
            )
        ),
        entry(
            "1.0.14",
            section(
                "更新記錄",
                "關於頁的更新記錄改成能看全部版本：當前版本在最上面，以前的版本逐版折疊在下面，點開就能看那一版改了什麼"
            )
        ),
        entry(
            "1.0.13",
            section(
                "製作",
                "新增第十種類型「日曆事件」：填標題、開始時間、結束時間（可選，不填按 1 小時算）、地點、備註，就能生成一張 QR，別人掃了可以直接把事件加入日曆",
                "時間填錯格式、填了不存在的日期、或者結束早於開始，都會用大白話指出來，不會生成一張錯的碼",
                "歷史里掃到的日曆事件，點「再做一個」也能帶著標題、時間、地點、備註回到製作頁，改好再生成；日曆事件也能存成常用模板"
            )
        ),
        entry(
            "1.0.12",
            section(
                "歷史",
                "新增時間篩選：全部時間／今天／近 7 天，和搜索、類型、格式篩選可以疊加用",
                "新增排序可選：最新優先／最早優先／收藏優先；選了非「最新優先」時列表平鋪顯示，不再分今天／更早兩組",
                "篩到一條不剩時，空狀態會講清記錄是被篩掉的（不是丟了），並能一鍵清除篩選"
            )
        ),
        entry(
            "1.0.11",
            section(
                "掃描",
                "取景框大小可以選小／中／大，在「設置 → 掃描」裡換，進掃描頁就按新大小顯示",
                "新增「暗光自動開手電筒」（默認關）：太暗時自動開手電筒，變亮後自動關；你手動關掉後，不會被立刻自動開回來"
            )
        ),
        entry(
            "1.0.10",
            section(
                "穩定性",
                "全 App 做了一輪兜底複查：分享圖片、保存文件、讀取記錄遇到異常時不再閃退，會給出大白話提示或安全跳過",
                "歷史記錄存滿 500 條時的列表、搜索與統計做了性能核查，保持流暢"
            ),
            section(
                "細節",
                "結果圖片卡的頁腳文字加深了，在淺色背景上看得更清",
                "四種主題（黑白／紫／粉／藍）在淺色與深色下的文字對比度逐項核對，全部達到易讀標準"
            )
        ),
        entry(
            "1.0.9",
            section(
                "新功能",
                "再做一個：歷史里的製作記錄多了「再做一個」，點一下，原來的內容自動填回製作頁，改不改都能直接再生成一張",
                "製作模板：常做的內容能存成模板排在製作頁上方，點一下整張表單就填好；最多存 20 個，隨時可以刪"
            )
        ),
        entry(
            "1.0.8",
            section(
                "新功能",
                "系統分享識別：在相冊、瀏覽器或聊天 App 里點「分享」選 TuxunQR，就能直接識別分享來的圖片里的碼",
                "分享文字做 QR：把一段文字分享給 TuxunQR，會自動帶進製作頁，接著就能生成 QR 碼"
            )
        ),
        entry(
            "1.0.7",
            section(
                "新功能",
                "保存尺寸可選：保存生成圖時可以選 512、1024 或 2048 像素，條碼按原比例縮放，不拉伸變形",
                "批量一鍵保存：批量生成的結果可以一鍵全部保存到 Download/TuxunQR"
            ),
            section(
                "體驗",
                "製作草稿自動保留：在製作頁填到一半離開，再回來時內容還在；草稿只存在本機"
            )
        ),
        entry(
            "1.0.6",
            section(
                "新功能",
                "歷史多選：勾選多條記錄，一次批量刪除、批量收藏或批量取消收藏",
                "按格式篩選：只列你歷史裡真出現過的格式，和搜索、一級篩選可以疊加使用"
            ),
            section(
                "體驗",
                "歷史頁頂部加了統計小卡：總數、收藏數、今日數，都是實時真數據"
            )
        ),
        entry(
            "1.0.5",
            section(
                "新功能",
                "相冊批量識別：一次選多張圖（最多 20 張）逐張識別，結果匯總成列表，點哪條看哪條",
                "連續掃描模式下從相冊選多張圖，識別到的會直接進本批列表"
            ),
            section(
                "體驗",
                "結果頁加了「再掃一個」，掃完一張接著掃下一張不用繞路"
            )
        ),
        entry(
            "1.0.4",
            section(
                "新功能",
                "結果圖片卡：掃描結果能存成一張圖片卡，也能直接分享圖片，對方不用裝 App 也能看清"
            ),
            section(
                "體驗",
                "啟動更快了：打開先進主頁，歷史記錄在後台載入",
                "大字體下各頁面不再擠，圖標按鈕補齊了無障礙說明"
            )
        ),
        entry(
            "1.0.3",
            section(
                "新功能",
                "批量生成：一行一個內容，一次做一批 QR 碼或條碼，每個都能單獨保存或分享，也會自動進歷史",
                "歷史備份與恢復：全部記錄能備份成一個文件，換手機或重裝後選備份文件就能恢復，重複和損壞的條目會自動跳過"
            )
        ),
        entry(
            "1.0.2",
            section(
                "新功能",
                "新增識別 Data Matrix、PDF417、Aztec 三種碼，物流標籤、證件和票據上的碼也能掃了",
                "結果頁、歷史記錄和導出的文件都會寫清掃到的是哪種碼"
            ),
            section(
                "體驗",
                "掃描更快了，舊手機也更跟得上",
                "環境太暗時，掃描頁會提醒你開手電筒，點一下就開"
            )
        ),
        entry(
            "1.0.1",
            section(
                "修復",
                "修復部分手機一打開相機就閃退的問題；相機打不開時會出提示卡，不會直接退出",
                "修復生成的圖片在相冊裡找不到的問題：改存到下載目錄 Download/TuxunQR，保存成功會告訴你文件名"
            ),
            section(
                "新功能",
                "連續掃描：一次連著掃一批，自動去重，掃完一起進歷史",
                "製作條碼：Code 128、EAN-13、UPC-A、Code 39，校驗位會自動算",
                "歷史能導出成 CSV 或 TXT 文件；掃描頁能縮放、切換前後攝像頭、點按對焦",
                "結果和製作各補齊到九種類型；反色碼也能識別；歷史能收藏、按今天／更早分組"
            ),
            section(
                "體驗",
                "設置按掃描／製作／外觀／數據／權限分好組，找東西更快；權限在第一次打開時集中問一次，拒絕了不再反覆彈"
            )
        ),
        entry(
            "1.0.0",
            section(
                "新功能",
                "相機掃描 QR 碼與常見條碼，也能從相冊導入圖片識別",
                "掃到網址一鍵打開、WiFi 一鍵連接、名片一鍵存聯繫人",
                "製作文字、網址、WiFi、名片四種 QR 碼，可保存和分享",
                "歷史記錄自動保存，可搜索、可刪除，點開就能再用"
            ),
            section(
                "體驗",
                "四種主題色（黑白、紫、粉、藍），第一次打開就能選，之後隨時換",
                "掃描成功有震動和提示音，都能在設置裡關掉",
                "全部識別在本機完成，不申請網絡權限，不收集任何數據"
            )
        )
    )

    /** The current version's entry (always the first one). */
    fun current(): ChangelogEntry = ENTRIES.first()

    /** All older versions, newest first. */
    fun previous(): List<ChangelogEntry> = ENTRIES.drop(1)
}
