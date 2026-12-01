package com.tuxunqr.android.data

/** One question/answer pair on the offline FAQ page. */
data class FaqEntry(val question: String, val answer: String)

/**
 * The FAQ shown on the About page's 「常見問題」 entry. Fully
 * offline; every answer describes what the app actually does
 * today (checked against the code, not aspirational). Wording
 * follows the house copy rules: 繁體「裡」、全角標點、功能全名。
 */
object Faq {

    val ENTRIES: List<FaqEntry> = listOf(
        FaqEntry(
            "相機權限被拒了怎麼辦？",
            "掃描頁的說明卡上就能重新授權；要是系統彈窗不再出現，卡上的按鈕會換成「去系統設置開啟」，" +
                "點了直接跳到系統設置開。也可以到「設置 → 權限」，點「去系統設置」開回來。" +
                "不想給相機權限也沒關係，在識別QR頁點「相冊導入」，選一張帶碼的圖片一樣能識別。" +
                "挑圖走的是系統照片選擇器，不用先授權。"
        ),
        FaqEntry(
            "保存的圖片在哪裡？",
            "生成的 QR 碼、條碼和結果圖片卡都存在下載目錄裡的 TuxunQR 文件夾（Download/TuxunQR），" +
                "文件名帶保存時間，在文件管理器或圖庫的下載相冊裡都能找到。"
        ),
        FaqEntry(
            "為什麼不用聯網？",
            "識別和生成全部在本機完成，TuxunQR 沒有申請聯網權限，掃到的內容不會上傳到任何地方。" +
                "點「打開網址」或「連接這個 WiFi」時，是交給系統瀏覽器和系統本身去處理的。"
        ),
        FaqEntry(
            "掃不到怎麼辦？",
            "先靠近一點、把碼對準取景框，光線暗時開手電筒；碼太小或離得遠，可以雙指捏合放大畫面，" +
                "或用取景框下方的滑桿。黑底白字的碼要在設置裡開著「反色碼識別」（默認是開的）。" +
                "還是掃不到，可以把圖片存下來，在識別QR頁從相冊導入識別。" +
                "另外，透過鏡面拍到、或前置鏡頭預覽截圖存下來的左右相反的鏡像碼，App 也會自動翻正再識別：" +
                "相冊導入會直接試；相機掃描每隔十幾幀試一次，對準多停一會兒就好。"
        ),
        FaqEntry(
            "歷史記錄會丟嗎？備份文件怎麼用？",
            "歷史記錄只存在本機，最多保留 500 條，超了會自動去掉最舊的。在歷史記錄頁點「備份」" +
                "能把歷史存成一個文件；換手機或重裝後，在歷史記錄頁點「恢復」選那個文件就能導回來。" +
                "備份時選全量備份，設置和常用模板也會一起帶上。"
        ),
        FaqEntry(
            "掃到的 WiFi 連不上怎麼辦？",
            "點「連接這個 WiFi」後會彈出系統確認框，要在框裡確認才會連。WEP 這類老加密方式" +
                "系統不讓 App 直接連，會改為幫你複製密碼，去系統的 WiFi 設置裡選那個網絡、貼上密碼手動連即可。"
        ),
        FaqEntry(
            "條碼生成後掃不出來怎麼辦？",
            "EAN-13 要填 12 或 13 位數字，UPC-A 要填 11 或 12 位，最後一位校驗位會自動補對；" +
                "Code39 只支持大寫字母、數字和少數符號。製作QR頁在你打字時就會即時提示哪裡不對，照著改即可。"
        ),
        FaqEntry(
            "換手機怎麼把數據搬過去？",
            "在舊手機的歷史記錄頁導出全量備份文件，用任意方式傳到新手機；新手機裝好 TuxunQR 後，" +
                "在歷史記錄頁點「恢復」選那個文件，歷史記錄、設置和常用模板都會回來。"
        )
    )
}
