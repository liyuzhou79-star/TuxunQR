package com.tuxunqr.android.util

import android.Manifest
import android.os.Build
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr

/**
 * The full permission catalogue: everything the app actually uses,
 * nothing speculative. The v1.0.70 permission audit traced every
 * manifest declaration back to real code and removed the ones with
 * no use point (notifications, media/storage reads, the legacy
 * write permission), so what is listed here is what the app holds.
 *
 * The camera is the only runtime permission the user must approve;
 * the rest are normal permissions Android grants automatically at
 * install. Photo and file picking need no permission at all — the
 * system pickers hand over a per-file grant — and are listed as
 * explanatory rows so the permissions page can say so.
 */
object PermissionCatalog {

    data class Entry(
        val title: String,
        val description: String,
        /** Runtime permission string on this device, or null when the system grants it automatically. */
        val runtimePermission: String?,
        /** Shown instead of a request button when [runtimePermission] is null. */
        val autoNote: String
    )

    fun entries(
        sdkInt: Int = Build.VERSION.SDK_INT,
        language: String = LanguageLogic.TRADITIONAL
    ): List<Entry> = listOf(
        Entry(
            title = tr("相機", language),
            description = tr("掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。", language),
            runtimePermission = Manifest.permission.CAMERA,
            autoNote = ""
        ),
        Entry(
            title = tr("相冊圖片", language),
            description = tr("從相冊挑圖片做識別時會用到。挑圖由系統照片選擇器管，你選哪張就只給哪張，不用先授權。", language),
            runtimePermission = null,
            autoNote = tr("用系統照片選擇器，不用授權", language)
        ),
        Entry(
            title = tr("震動", language),
            description = tr("掃描成功震一下確認掃到了。", language),
            runtimePermission = null,
            autoNote = tr("系統自動給", language)
        ),
        Entry(
            title = tr("WiFi 連接", language),
            description = tr("掃到 WiFi 碼時，請系統幫你連上那個網絡。", language),
            runtimePermission = null,
            autoNote = tr("系統自動給", language)
        ),
        Entry(
            title = tr("網絡狀態", language),
            description = tr("連 WiFi 時配合系統看一眼網絡通不通。", language),
            runtimePermission = null,
            autoNote = tr("系統自動給", language)
        ),
        Entry(
            title = tr("保存圖片", language),
            description = tr("把生成好的碼存進下載目錄，圖庫和文件管理器都能找到。", language),
            runtimePermission = null,
            autoNote = tr("存下載目錄不用問，系統自動給", language)
        )
    )

    /** The runtime permissions to ask for on this device, in ask order. */
    fun runtimePermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        entries(sdkInt).mapNotNull { it.runtimePermission }.distinct()
}
