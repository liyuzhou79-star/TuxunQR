package com.tuxunqr.android.util

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.Environment
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.tuxunqr.android.qr.ScanContent
import java.io.File
import java.io.OutputStream

/** Everything a result screen can do with a piece of content. */
object Actions {

    fun openUrl(context: Context, url: String): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Alipay's published scan-pay entry (v1.0.104): opens the
     * payment page for a qr.alipay.com code directly. False when
     * nothing handles it — not installed, or a version without the
     * entry — and the caller says so honestly.
     */
    fun openAlipayPayment(context: Context, qrCodeUrl: String): Boolean =
        try {
            val uri = "alipays://platformapi/startapp?saId=10000007&qrcode=" +
                Uri.encode(qrCodeUrl)
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }

    /**
     * Launch another app by its package (the WeChat / UnionPay
     * openers, v1.0.104). False when the app is not installed.
     */
    fun openApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager
            .getLaunchIntentForPackage(packageName) ?: return false
        return try {
            context.startActivity(
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun copyText(context: Context, text: String, sensitive: Boolean = false) {
        try {
            val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    ?: return
            val clip = ClipData.newPlainText("TuxunQR", text)
            if (sensitive) {
                // Android's Secure Clipboard Handling guidance:
                // passwords and credentials must be flagged so the
                // system does not preview the content in its
                // "Copied" confirmation (Android 13+). The flag is
                // a compile-time string constant, safe below API 33.
                clip.description.extras.putBoolean(
                    ClipDescription.EXTRA_IS_SENSITIVE, true
                )
            }
            clipboard.setPrimaryClip(clip)
        } catch (e: Exception) {
            // clipboard access can be denied in odd states; copying
            // is a convenience, never worth crashing the result page
        }
    }

    fun shareText(
        context: Context,
        text: String,
        language: String = LanguageLogic.TRADITIONAL
    ) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(
                Intent.createChooser(intent, tr("分享", language))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            // no receiver available; the user still has copy
        }
    }

    fun saveContact(context: Context, contact: ScanContent.Contact): Boolean = try {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            if (contact.name.isNotBlank()) {
                putExtra(ContactsContract.Intents.Insert.NAME, contact.name)
            }
            contact.phones.firstOrNull()?.let {
                putExtra(ContactsContract.Intents.Insert.PHONE, it)
            }
            contact.emails.firstOrNull()?.let {
                putExtra(ContactsContract.Intents.Insert.EMAIL, it)
            }
            contact.org?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.COMPANY, it)
            }
            contact.address?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.POSTAL, it)
            }
            contact.note?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.NOTES, it)
            }
            // The simple extras hold only the first phone/email;
            // everything beyond that (further numbers, the website)
            // rides as structured data rows planned by
            // ContactSaveLogic. Assembling them is best-effort: if
            // anything goes wrong the extra rows are dropped, never
            // the whole contact.
            val extraRows = com.tuxunqr.android.qr.ContactSaveLogic
                .additionalRows(contact)
            if (extraRows.isNotEmpty()) {
                try {
                    val rows = ArrayList<ContentValues>()
                    for (row in extraRows) {
                        rows += ContentValues().apply {
                            when (row.kind) {
                                com.tuxunqr.android.qr.ContactSaveLogic.RowKind.PHONE -> {
                                    put(
                                        ContactsContract.Data.MIMETYPE,
                                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                                    )
                                    put(
                                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                                        row.value
                                    )
                                }
                                com.tuxunqr.android.qr.ContactSaveLogic.RowKind.EMAIL -> {
                                    put(
                                        ContactsContract.Data.MIMETYPE,
                                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE
                                    )
                                    put(
                                        ContactsContract.CommonDataKinds.Email.ADDRESS,
                                        row.value
                                    )
                                }
                                com.tuxunqr.android.qr.ContactSaveLogic.RowKind.WEBSITE -> {
                                    put(
                                        ContactsContract.Data.MIMETYPE,
                                        ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE
                                    )
                                    put(
                                        ContactsContract.CommonDataKinds.Website.URL,
                                        row.value
                                    )
                                }
                            }
                        }
                    }
                    putParcelableArrayListExtra(
                        ContactsContract.Intents.Insert.DATA, rows
                    )
                } catch (e: Exception) {
                    // extra rows are a bonus, not a requirement
                }
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Save a bare phone number or email address as a new contact:
     * same insert-intent shape and same never-crash discipline as
     * [saveContact] — the system's contact editor opens prefilled
     * and the user confirms, so no contacts permission is needed.
     */
    fun saveContactPrefill(
        context: Context,
        prefill: com.tuxunqr.android.qr.ContactSaveLogic.Prefill
    ): Boolean = try {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            prefill.name?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.NAME, it)
            }
            prefill.phone?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.PHONE, it)
            }
            prefill.email?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.EMAIL, it)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Ask the system to join a scanned Wi-Fi network. The system shows
     * its own confirmation UI; [onResult] reports back true/false.
     */
    fun connectWifi(context: Context, wifi: ScanContent.Wifi, onResult: (Boolean) -> Unit) {
        try {
            val password = wifi.password
            val security = wifi.security.uppercase()
            // The platform specifier supports WPA2/WPA3 and open networks
            // only; WEP cannot be joined this way, so report failure and
            // let the UI offer the copy-password fallback instead.
            if (security.contains("WEP")) {
                onResult(false)
                return
            }
            val builder = WifiNetworkSpecifier.Builder().setSsid(wifi.ssid)
            if (security.contains("WPA") && !password.isNullOrEmpty()) {
                builder.setWpa2Passphrase(password)
            }
            if (wifi.hidden) builder.setIsHiddenSsid(true)
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .setNetworkSpecifier(builder.build())
                .build()
            val manager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            manager.requestNetwork(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    onResult(true)
                }

                override fun onUnavailable() {
                    onResult(false)
                }
            }, 30_000)
        } catch (e: Exception) {
            onResult(false)
        }
    }

    fun openWifiSettings(context: Context) {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(android.provider.Settings.Panel.ACTION_WIFI)
            } else {
                Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            // nowhere to go; caller shows a message
        }
    }

    /** Outcome of saving a code image: a file name, or a plain-language reason. */
    sealed interface SaveImageResult {
        data class Ok(val fileName: String) : SaveImageResult
        data class Failed(val reason: String) : SaveImageResult
    }

    /**
     * Save a code image into the public Download/TuxunQR folder.
     *
     * v1.0.0 saved into MediaStore.Images without ever touching
     * IS_PENDING, so on some ROMs (the user's Flyme gallery among
     * them) the row stayed unpublished and the image was nowhere to
     * be found. Now: insert with IS_PENDING=1, write, verify bytes
     * actually landed, then publish with IS_PENDING=0. Failures clean
     * up the pending row and report a plain-language reason — nothing
     * fails silently any more.
     */
    fun saveBitmapToDownloads(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        language: String = LanguageLogic.TRADITIONAL
    ): SaveImageResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStoreDownloads(context, bitmap, fileName, language)
        } else {
            saveViaLegacyDownloads(bitmap, fileName, language)
        }
    }

    private fun saveViaMediaStoreDownloads(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        language: String = LanguageLogic.TRADITIONAL
    ): SaveImageResult {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "image/png")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/TuxunQR")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(collection, values)
        } catch (e: Exception) {
            null
        } ?: return SaveImageResult.Failed(
            tr("系統下載目錄沒能新建文件，可能存儲不可用", language)
        )

        var stream: OutputStream? = null
        return try {
            stream = resolver.openOutputStream(uri, "w")
            val written = stream?.let { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
            stream?.flush()
            if (!written) {
                resolver.delete(uri, null, null)
                return SaveImageResult.Failed(tr("圖片寫不進去，可能是存儲空間不足", language))
            }
            // Verify the row really holds data before publishing it.
            val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (size <= 0L) {
                resolver.delete(uri, null, null)
                return SaveImageResult.Failed(tr("保存後沒找到文件內容，請再試一次", language))
            }
            val publish = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(uri, publish, null, null)
            SaveImageResult.Ok(fileName)
        } catch (e: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (ignored: Exception) {
                // best effort cleanup of the pending row
            }
            SaveImageResult.Failed(
                tr("保存失敗：%s", language).format(
                    e.message ?: tr("系統沒回應", language)
                )
            )
        } finally {
            try {
                stream?.close()
            } catch (ignored: Exception) {
                // already closed
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyDownloads(
        bitmap: Bitmap,
        fileName: String,
        language: String = LanguageLogic.TRADITIONAL
    ): SaveImageResult {
        // API 28 and below only — unreachable while minSdk is 29,
        // kept purely as a safety net in case minSdk ever drops.
        // The matching WRITE_EXTERNAL_STORAGE declaration was removed
        // by the v1.0.70 permission audit (its maxSdkVersion 28 cap
        // meant it never applied to any installable device); if
        // minSdk ever drops below 29, that declaration must come back
        // together with this branch becoming reachable.
        return try {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "TuxunQR"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    return SaveImageResult.Failed(tr("圖片寫不進去，可能是存儲空間不足", language))
                }
            }
            if (file.length() <= 0L) {
                file.delete()
                SaveImageResult.Failed(tr("保存後沒找到文件內容，請再試一次", language))
            } else {
                SaveImageResult.Ok(fileName)
            }
        } catch (e: Exception) {
            SaveImageResult.Failed(
                tr("保存失敗：%s", language).format(
                    e.message ?: tr("系統沒回應", language)
                )
            )
        }
    }

    fun dial(context: Context, number: String): Boolean = try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    fun sendEmail(context: Context, email: ScanContent.Email): Boolean = try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${email.address}")
            email.subject?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
            email.body?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_TEXT, it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    fun sendSms(context: Context, sms: ScanContent.Sms): Boolean = try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${sms.number}")
            sms.body?.takeIf { it.isNotBlank() }?.let { putExtra("sms_body", it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    fun openGeo(context: Context, geo: ScanContent.Geo): Boolean = try {
        val uri = if (!geo.query.isNullOrBlank()) {
            Uri.parse("geo:${geo.latitude},${geo.longitude}?q=${Uri.encode(geo.query)}")
        } else {
            Uri.parse("geo:${geo.latitude},${geo.longitude}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    fun addCalendarEvent(context: Context, event: ScanContent.CalendarEvent): Boolean = try {
        // Field decisions (blank filtering, all-day anchoring to
        // UTC day boundaries) live in CalendarInsertLogic; this
        // only copies the assembled fields into the intent.
        val fields = com.tuxunqr.android.qr.CalendarInsertLogic.fieldsFor(event)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            fields.title?.let { putExtra(CalendarContract.Events.TITLE, it) }
            fields.beginMs?.let { putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
            fields.endMs?.let { putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
            if (fields.allDay) {
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            }
            fields.location?.let { putExtra(CalendarContract.Events.EVENT_LOCATION, it) }
            fields.description?.let { putExtra(CalendarContract.Events.DESCRIPTION, it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    /** Total size of the share-image cache (cacheDir/shared). */
    fun shareCacheSizeBytes(context: Context): Long {
        return try {
            val dir = File(context.cacheDir, "shared")
            if (!dir.exists()) {
                0L
            } else {
                dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Delete every share-cache copy and report how many bytes were
     * freed. Only cacheDir/shared is touched — history, settings,
     * templates and drafts live elsewhere and are never deleted.
     */
    fun clearShareCache(context: Context): Long {
        return try {
            val dir = File(context.cacheDir, "shared")
            if (!dir.exists()) return 0L
            var freed = 0L
            dir.walkTopDown().filter { it.isFile }.forEach { file ->
                val size = file.length()
                if (file.delete()) freed += size
            }
            freed
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Share a whole batch of QR bitmaps through the system chooser
     * (ACTION_SEND_MULTIPLE), each via its own cache file planned by
     * BatchShareLogic. All-or-nothing: if any image fails to write,
     * nothing is sent and the caller hears false.
     */
    fun shareBitmaps(
        context: Context,
        bitmaps: List<Bitmap>,
        language: String = LanguageLogic.TRADITIONAL
    ): Boolean {
        if (bitmaps.isEmpty()) return false
        return try {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val names = com.tuxunqr.android.qr.BatchShareLogic
                .fileNames(bitmaps.size, System.currentTimeMillis())
            val uris = ArrayList<Uri>()
            for ((index, bitmap) in bitmaps.withIndex()) {
                val file = File(dir, names[index])
                val written = file.outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                if (!written) return false
                uris += FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )
            }
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // Some receivers only honour grants carried on the
                // ClipData, not the intent flag alone.
                clipData = ClipData.newRawUri("TuxunQR", uris.first()).apply {
                    for (uri in uris.drop(1)) addItem(ClipData.Item(uri))
                }
            }
            context.startActivity(
                Intent.createChooser(intent, tr("分享 QR 碼", language))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Share a QR bitmap through the system chooser via a cache file.
     * Returns false when anything along the way fails (cache write,
     * provider, no receiver) instead of letting it crash the caller.
     */
    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        language: String = LanguageLogic.TRADITIONAL
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val file = File(dir, "tuxunqr-${System.currentTimeMillis()}.png")
            val written = file.outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            if (!written) return false
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, tr("分享 QR 碼", language))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }
}
