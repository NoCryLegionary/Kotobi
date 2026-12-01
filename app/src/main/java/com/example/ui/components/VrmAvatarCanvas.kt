package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.CostumeCatalog
import com.example.model.CompanionEmotion
import java.io.ByteArrayInputStream

private const val TAG = "VrmAvatarCanvas"
private const val VIRTUAL_ORIGIN = "https://kotobi.local"

private enum class VrmRenderStatus {
    LOADING,
    READY,
    ERROR
}

/**
 * Transparent WebGL 3D VRM 1.0 Avatar renderer powered strictly by Three.js + @pixiv/three-vrm.
 * Loads only real `.vrm` models from [CostumeCatalog], disposes previous VRM resources via
 * `VRMUtils.deepDispose` on costume change, and runs SpringBone physics, LookAt tracking,
 * facial expressions (Trip / Normal / Cilveli), and TTS lip-sync.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VrmAvatarCanvas(
    costumeId: String,
    lookAtX: Float,
    lookAtY: Float,
    dragTilt: Float = 0f,
    greetingTrigger: Int = 0,
    emotion: CompanionEmotion = CompanionEmotion.NEUTRAL,
    isSpeaking: Boolean = false,
    isShowcaseMode: Boolean = false,
    interceptTouchesInWebView: Boolean = false,
    modifier: Modifier = Modifier
) {
    val costume = remember(costumeId) { CostumeCatalog.byId(costumeId) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageReady by remember { mutableStateOf(false) }
    var renderStatus by remember { mutableStateOf(VrmRenderStatus.LOADING) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun safeEvalJs(script: String) {
        val wv = webViewRef ?: return
        if (!isPageReady) return
        try {
            wv.evaluateJavascript(script, null)
        } catch (e: Exception) {
            Log.w(TAG, "Skipped JS eval on detached WebView", e)
        }
    }

    fun pushCostumeAndState() {
        val safeId = costume.id.replace("'", "")
        val safeUrl = costume.modelUrl.replace("'", "")
        val safeEmotion = emotion.code.replace("'", "")
        val mode = if (isShowcaseMode) "showcase" else "companion"
        safeEvalJs(
            "window.KotoBiVrm && (window.KotoBiVrm.setMode('$mode'), window.KotoBiVrm.setCostume('$safeId', '$safeUrl'), window.KotoBiVrm.setEmotion('$safeEmotion'), window.KotoBiVrm.setSpeaking($isSpeaking));"
        )
    }

    LaunchedEffect(isPageReady, costume.id, costume.modelUrl, isShowcaseMode) {
        if (isPageReady) {
            pushCostumeAndState()
        }
    }

    LaunchedEffect(isPageReady, emotion) {
        if (isPageReady) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setEmotion('${emotion.code}');")
        }
    }

    LaunchedEffect(isPageReady, isSpeaking) {
        if (isPageReady) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setSpeaking($isSpeaking);")
        }
    }

    LaunchedEffect(isPageReady, lookAtX, lookAtY) {
        if (isPageReady) {
            safeEvalJs(
                "window.KotoBiVrm && window.KotoBiVrm.setLookAt(${lookAtX.coerceIn(-1f, 1f)}, ${lookAtY.coerceIn(-1f, 1f)});"
            )
        }
    }

    LaunchedEffect(isPageReady, dragTilt) {
        if (isPageReady) {
            safeEvalJs(
                "window.KotoBiVrm && window.KotoBiVrm.setDragTilt(${dragTilt.coerceIn(-1f, 1f)});"
            )
        }
    }

    LaunchedEffect(isPageReady, greetingTrigger) {
        if (isPageReady && greetingTrigger > 0) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.triggerGreeting();")
        }
    }

    DisposableEffect(reloadNonce) {
        onDispose {
            val wv = webViewRef
            webViewRef = null
            isPageReady = false
            try {
                wv?.stopLoading()
                wv?.onPause()
                (wv?.parent as? ViewGroup)?.removeView(wv)
                wv?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier.testTag(
            if (isShowcaseMode) "vrm_showcase_canvas" else "vrm_companion_canvas"
        ),
        contentAlignment = Alignment.Center
    ) {
        key(reloadNonce) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val assetManager = viewContext.assets
                    val webView = object : WebView(viewContext) {
                        @SuppressLint("ClickableViewAccessibility")
                        override fun onTouchEvent(event: android.view.MotionEvent?): Boolean {
                            return if (interceptTouchesInWebView) super.onTouchEvent(event) else false
                        }
                    }

                    val bridge = object {
                        @JavascriptInterface
                        fun onStatus(status: String, message: String) {
                            mainHandler.post {
                                renderStatus = when (status) {
                                    "ready" -> VrmRenderStatus.READY
                                    "error" -> VrmRenderStatus.ERROR
                                    else -> VrmRenderStatus.LOADING
                                }
                            }
                        }
                    }

                    webView.apply {
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        overScrollMode = WebView.OVER_SCROLL_NEVER
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                        }

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = false
                            allowFileAccess = false
                            allowContentAccess = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        }

                        addJavascriptInterface(bridge, "AndroidVrmBridge")

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val uri: Uri = request?.url ?: return null

                                // 1. Serve the local VRM viewer HTML from virtual origin
                                if (uri.host == "kotobi.local") {
                                    val rawPath = uri.path.orEmpty().trimStart('/')
                                    val assetPath = if (rawPath.isBlank()) "vrm/vrm_viewer.html" else "vrm/$rawPath"
                                    return try {
                                        val stream = assetManager.open(assetPath)
                                        val mimeType = when {
                                            assetPath.endsWith(".html") -> "text/html"
                                            assetPath.endsWith(".js") -> "application/javascript"
                                            assetPath.endsWith(".vrm") || assetPath.endsWith(".glb") -> "application/octet-stream"
                                            assetPath.endsWith(".json") -> "application/json"
                                            else -> "application/octet-stream"
                                        }
                                        WebResourceResponse(
                                            mimeType,
                                            if (mimeType.startsWith("text/") || mimeType == "application/javascript") "utf-8" else null,
                                            200,
                                            "OK",
                                            mapOf(
                                                "Access-Control-Allow-Origin" to "*",
                                                "Cache-Control" to "no-cache"
                                            ),
                                            stream
                                        )
                                    } catch (_: Exception) {
                                        WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            404,
                                            "Not Found",
                                            mapOf("Access-Control-Allow-Origin" to "*"),
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                }

                                // 2. Optional local acceleration if an identical .vrm file is already bundled in assets/models/
                                val path = uri.path.orEmpty()
                                if (uri.host == "cdn.jsdelivr.net" && path.endsWith(".vrm")) {
                                    val fileName = uri.lastPathSegment.orEmpty()
                                    if (fileName.endsWith(".vrm") && !fileName.contains('/')) {
                                        try {
                                            val localStream = assetManager.open("models/$fileName")
                                            return WebResourceResponse(
                                                "application/octet-stream",
                                                null,
                                                200,
                                                "OK",
                                                mapOf(
                                                    "Access-Control-Allow-Origin" to "*",
                                                    "Cache-Control" to "public, max-age=86400"
                                                ),
                                                localStream
                                            )
                                        } catch (_: Exception) {
                                            // Not bundled locally; let Chromium fetch directly from jsDelivr CDN
                                        }
                                    }
                                }

                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isPageReady = true
                                pushCostumeAndState()
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                Log.w(
                                    TAG,
                                    "WebView renderer terminated (didCrash=${detail?.didCrash()}); detaching WebView cleanly."
                                )
                                isPageReady = false
                                webViewRef = null
                                renderStatus = VrmRenderStatus.ERROR
                                try {
                                    view?.stopLoading()
                                    (view?.parent as? ViewGroup)?.removeView(view)
                                    view?.destroy()
                                } catch (_: Exception) {
                                }
                                return true
                            }
                        }

                        loadUrl("$VIRTUAL_ORIGIN/vrm_viewer.html")
                    }

                    webViewRef = webView
                    webView
                }
            )
        }

        if (renderStatus == VrmRenderStatus.LOADING) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(if (isShowcaseMode) 30.dp else 22.dp)
                    .testTag("vrm_loading_indicator"),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        } else if (renderStatus == VrmRenderStatus.ERROR) {
            Surface(
                onClick = {
                    renderStatus = VrmRenderStatus.LOADING
                    if (webViewRef != null && isPageReady) {
                        safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.reloadModel();")
                    } else {
                        reloadNonce++
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .padding(8.dp)
                    .testTag("vrm_retry_button"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.vrm_retry_action),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.vrm_retry_action),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
