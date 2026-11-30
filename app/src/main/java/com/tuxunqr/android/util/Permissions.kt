package com.tuxunqr.android.util

import android.Manifest
import android.os.Build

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

    fun entries(sdkInt: Int = Build.VERSION.SDK_INT): List<Entry> = listOf(
        Entry(
            title = "相機",
            description = "掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。",
            runtimePermission = Manifest.permission.CAMERA,
            autoNote = ""
        ),
        Entry(
            title = "相冊圖片",
            description = "從相冊挑圖片做識別時會用到。挑圖由系統照片選擇器管，你選哪張就只給哪張，不用先授權。",
            runtimePermission = null,
            autoNote = "用系統照片選擇器，不用授權"
        ),
        Entry(
            title = "震動",
            description = "掃描成功震一下確認掃到了。",
            runtimePermission = null,
            autoNote = "系統自動給"
        ),
        Entry(
            title = "WiFi 連接",
            description = "掃到 WiFi 碼時，請系統幫你連上那個網絡。",
            runtimePermission = null,
            autoNote = "系統自動給"
        ),
        Entry(
            title = "網絡狀態",
            description = "連 WiFi 時配合系統看一眼網絡通不通。",
            runtimePermission = null,
            autoNote = "系統自動給"
        ),
        Entry(
            title = "保存圖片",
            description = "把生成好的碼存進下載目錄，圖庫和文件管理器都能找到。",
            runtimePermission = null,
            autoNote = "存下載目錄不用問，系統自動給"
        )
    )

    /** The runtime permissions to ask for on this device, in ask order. */
    fun runtimePermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        entries(sdkInt).mapNotNull { it.runtimePermission }.distinct()
}
