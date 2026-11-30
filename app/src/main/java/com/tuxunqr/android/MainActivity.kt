package com.tuxunqr.android

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tuxunqr.android.ui.NavTargetBus
import com.tuxunqr.android.ui.ShareBus
import com.tuxunqr.android.ui.TuxunQRApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        publishIntent(intent)
        setContent {
            TuxunQRApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        publishIntent(intent)
    }

    /**
     * Route launcher shortcuts and system shares into the one-shot
     * buses the Compose side consumes. Everything is best-effort:
     * a malformed share intent simply lands nowhere.
     */
    private fun publishIntent(intent: Intent?) {
        try {
            NavTargetBus.target = intent?.getStringExtra(EXTRA_TARGET)
            if (intent?.action != Intent.ACTION_SEND) return
            val type = intent.type ?: return
            when {
                type.startsWith("image/") -> {
                    val uri = sharedStreamUri(intent)
                    if (uri != null) ShareBus.imageUri = uri.toString()
                }
                type.startsWith("text/") -> {
                    intent.getStringExtra(Intent.EXTRA_TEXT)?.let { ShareBus.text = it }
                }
            }
        } catch (e: Exception) {
            // a broken share must never take the launcher down
        }
    }

    private fun sharedStreamUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }

    companion object {
        const val EXTRA_TARGET = "target"
    }
}
