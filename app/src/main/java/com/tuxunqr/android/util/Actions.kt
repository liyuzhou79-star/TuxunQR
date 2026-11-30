package com.tuxunqr.android.util

import android.content.ClipData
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

    fun copyText(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("TuxunQR", text))
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(intent, "分享").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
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

    /** Save a QR bitmap into Pictures/TuxunQR via MediaStore (no permission needed on API 29+). */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TuxunQR")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        var stream: OutputStream? = null
        return try {
            stream = resolver.openOutputStream(uri)
            stream?.let { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
        } catch (e: Exception) {
            false
        } finally {
            stream?.close()
        }
    }

    /** Share a QR bitmap through the system chooser via a cache file. */
    fun shareBitmap(context: Context, bitmap: Bitmap) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "tuxunqr-${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "分享 QR 碼")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
