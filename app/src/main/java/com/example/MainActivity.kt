package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.overlay.AndroidOverlayBridge
import com.example.ui.KotoBiApp
import com.example.ui.theme.KotoBiTheme

class MainActivity : ComponentActivity() {

    private var overlayOpenChatNonce by mutableIntStateOf(0)
    private var overlayReturnedNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeOverlayIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
        setContent {
            KotoBiTheme {
                KotoBiApp(
                    overlayOpenChatNonce = overlayOpenChatNonce,
                    overlayReturnedNonce = overlayReturnedNonce
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeOverlayIntent(intent)
    }

    private fun consumeOverlayIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(AndroidOverlayBridge.EXTRA_OPEN_CHAT, false)) {
            overlayOpenChatNonce++
            intent.removeExtra(AndroidOverlayBridge.EXTRA_OPEN_CHAT)
        }
        if (intent.getBooleanExtra(AndroidOverlayBridge.EXTRA_RETURNED_FROM_OVERLAY, false)) {
            overlayReturnedNonce++
            intent.removeExtra(AndroidOverlayBridge.EXTRA_RETURNED_FROM_OVERLAY)
        }
    }
}
