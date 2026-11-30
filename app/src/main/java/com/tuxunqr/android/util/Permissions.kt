package com.tuxunqr.android.util

import android.Manifest
import android.os.Build

/**
 * The full permission catalogue. Everything the app uses now — and
 * what already-announced features (continuous scan, barcode creation,
 * history export) will use — is declared in the manifest up front,
 * so future features never need to ask for a new permission.
 *
 * Only a few are runtime permissions the user must approve; the rest
 * are normal permissions Android grants automatically at install.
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
            title = "通知",
            description = "之後有需要提醒你的功能時用，先授了以後就不用再問。",
            runtimePermission = if (sdkInt >= 33) Manifest.permission.POST_NOTIFICATIONS else null,
            autoNote = "這個系統版本不用問，系統自動給"
        ),
        Entry(
            title = "相冊圖片",
            description = "從相冊挑圖片做識別時會用到；平時導入也可以用系統照片選擇器，不給也能用。",
            runtimePermission = if (sdkInt >= 33) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            },
            autoNote = ""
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
            runtimePermission = if (sdkInt <= 28) Manifest.permission.WRITE_EXTERNAL_STORAGE else null,
            autoNote = "新系統存下載目錄不用問，系統自動給"
        )
    )

    /** The runtime permissions to ask for on this device, in ask order. */
    fun runtimePermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        entries(sdkInt).mapNotNull { it.runtimePermission }.distinct()
}
