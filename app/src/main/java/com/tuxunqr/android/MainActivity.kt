package com.tuxunqr.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tuxunqr.android.ui.NavTargetBus
import com.tuxunqr.android.ui.TuxunQRApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NavTargetBus.target = intent?.getStringExtra(EXTRA_TARGET)
        setContent {
            TuxunQRApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NavTargetBus.target = intent.getStringExtra(EXTRA_TARGET)
    }

    companion object {
        const val EXTRA_TARGET = "target"
    }
}
