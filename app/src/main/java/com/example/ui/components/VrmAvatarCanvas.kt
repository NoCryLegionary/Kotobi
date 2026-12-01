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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.CostumeCatalog
import com.example.model.CompanionEmotion
import com.example.model.VrmPoseMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "VrmAvatarCanvas"
private const val VIRTUAL_ORIGIN = "https://kotobi.local"

private enum class VrmRenderStatus {
    LOADING,
    READY,
    ERROR
}

/**
 * Guarantees strictly ONE active Android WebView WebGL context at a time across the app.
 * Showcase/Wardrobe 3D preview (`priority = 1`) preempts the background Floating Companion
 * (`priority = 0`), and a new WebView only mounts after the previous context completes its
 * JS `cancelAnimationFrame` -> `VRMUtils.deepDispose` -> `renderer.dispose()` teardown.
 */
internal object VrmWebGlLeaseManager {
    private val nextToken = AtomicInteger(1)
    private val registrations = LinkedHashMap<Int, Int>() // token -> priority
    private val _desiredOwner = MutableStateFlow<Int?>(null)
    private val _mountedOwner = MutableStateFlow<Int?>(null)

    val desiredOwner: StateFlow<Int?> = _desiredOwner.asStateFlow()
    val mountedOwner: StateFlow<Int?> = _mountedOwner.asStateFlow()

    @Synchronized
    fun register(priority: Int): Int {
        val token = nextToken.getAndIncrement()
        registrations[token] = priority
        recomputeDesiredOwnerLocked()
        return token
    }

    @Synchronized
    fun unregister(token: Int) {
        registrations.remove(token)
        recomputeDesiredOwnerLocked()
    }

    @Synchronized
    fun markMounted(token: Int) {
        if (_desiredOwner.value == token && (_mountedOwner.value == null || _mountedOwner.value == token)) {
            _mountedOwner.value = token
        }
    }

    @Synchronized
    fun markDisposed(token: Int) {
        if (_mountedOwner.value == token) {
            _mountedOwner.value = null
        }
        recomputeDesiredOwnerLocked()
    }

    private fun recomputeDesiredOwnerLocked() {
        val winner = registrations.entries
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            ?.key
        _desiredOwner.value = winner
    }
}

/**
 * Transparent WebGL 3D VRM 1.0 Avatar renderer powered strictly by Three.js + @pixiv/three-vrm.
 * Loads only real `.vrm` models from [CostumeCatalog], aborts superseded downloads cleanly,
 * disposes previous VRM resources via `VRMUtils.deepDispose`, and runs SpringBone physics,
 * LookAt tracking, facial expressions, TTS lip-sync, and `idle` / `walk` / `sit_swing` poses.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VrmAvatarCanvas(
    costumeId: String,
    lookAtX: Float,
    lookAtY: Float,
    dragTilt: Float = 0f,
    walkFacing: Float = 0f,
    poseMode: VrmPoseMode = VrmPoseMode.IDLE,
    greetingTrigger: Int = 0,
    waveTrigger: Int = 0,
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
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val leasePriority = if (isShowcaseMode) 1 else 0
    val leaseToken = remember(isShowcaseMode) { VrmWebGlLeaseManager.register(leasePriority) }
    val desiredOwner by VrmWebGlLeaseManager.desiredOwner.collectAsState()
    val mountedOwner by VrmWebGlLeaseManager.mountedOwner.collectAsState()
    val canMountWebView = desiredOwner == leaseToken && (mountedOwner == null || mountedOwner == leaseToken)

    DisposableEffect(leaseToken) {
        onDispose {
            VrmWebGlLeaseManager.unregister(leaseToken)
        }
    }

    fun destroyWebViewGracefully(wv: WebView?, onDestroyed: () -> Unit) {
        if (wv == null) {
            onDestroyed()
            return
        }
        var finalized = false
        fun finishNativeDestroy() {
            if (finalized) return
            finalized = true
            try {
                wv.stopLoading()
                wv.onPause()
                wv.loadUrl("about:blank")
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.removeAllViews()
                wv.destroy()
            } catch (_: Exception) {
            }
            onDestroyed()
        }
        try {
            // Stop RAF loop, set isDisposed = true, deepDispose VRM & dispose WebGLRenderer BEFORE destroying WebView
            wv.evaluateJavascript("window.KotoBiVrm && window.KotoBiVrm.dispose();") {
                mainHandler.post { finishNativeDestroy() }
            }
            mainHandler.postDelayed({ finishNativeDestroy() }, 90L)
        } catch (_: Exception) {
            finishNativeDestroy()
        }
    }

    fun safeEvalJs(script: String) {
        val wv = webViewRef ?: return
        if (!isPageReady || !canMountWebView) return
        try {
            wv.evaluateJavascript(script, null)
        } catch (e: Exception) {
            Log.w(TAG, "Skipped JS eval on detached WebView", e)
        }
    }

    fun pushCostumeAndState() {
        val safeId = costume.id.replace("'", "")
        val safeUrl = costume.modelUrl.replace("'", "")
        val safeFallback = costume.fallbackModelUrl.replace("'", "")
        val safeEmotion = emotion.code.replace("'", "")
        val safePose = poseMode.code.replace("'", "")
        val mode = if (isShowcaseMode) "showcase" else "companion"
        safeEvalJs(
            "window.KotoBiVrm && (" +
                "window.KotoBiVrm.setMode('$mode'), " +
                "window.KotoBiVrm.setPoseMode('$safePose'), " +
                "window.KotoBiVrm.setCostume('$safeId', '$safeUrl', '$safeFallback'), " +
                "window.KotoBiVrm.setEmotion('$safeEmotion'), " +
                "window.KotoBiVrm.setSpeaking($isSpeaking)" +
                ");"
        )
    }

    LaunchedEffect(isPageReady, canMountWebView, costume.id, costume.modelUrl, costume.fallbackModelUrl, isShowcaseMode) {
        if (isPageReady && canMountWebView) {
            pushCostumeAndState()
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, poseMode) {
        if (isPageReady && canMountWebView) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setPoseMode('${poseMode.code}');")
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, walkFacing) {
        if (isPageReady && canMountWebView) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setWalkFacing(${walkFacing.coerceIn(-1f, 1f)});")
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, emotion) {
        if (isPageReady && canMountWebView) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setEmotion('${emotion.code}');")
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, isSpeaking) {
        if (isPageReady && canMountWebView) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.setSpeaking($isSpeaking);")
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, lookAtX, lookAtY) {
        if (isPageReady && canMountWebView) {
            safeEvalJs(
                "window.KotoBiVrm && window.KotoBiVrm.setLookAt(${lookAtX.coerceIn(-1f, 1f)}, ${lookAtY.coerceIn(-1f, 1f)});"
            )
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, dragTilt) {
        if (isPageReady && canMountWebView) {
            safeEvalJs(
                "window.KotoBiVrm && window.KotoBiVrm.setDragTilt(${dragTilt.coerceIn(-1f, 1f)});"
            )
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, greetingTrigger) {
        if (isPageReady && canMountWebView && greetingTrigger > 0) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.triggerGreeting();")
        }
    }

    LaunchedEffect(isPageReady, canMountWebView, waveTrigger) {
        if (isPageReady && canMountWebView && waveTrigger > 0) {
            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.triggerWave();")
        }
    }

    Box(
        modifier = modifier.testTag(
            if (isShowcaseMode) "vrm_showcase_canvas" else "vrm_companion_canvas"
        ),
        contentAlignment = Alignment.Center
    ) {
        if (canMountWebView) {
            DisposableEffect(leaseToken, reloadNonce) {
                VrmWebGlLeaseManager.markMounted(leaseToken)
                renderStatus = VrmRenderStatus.LOADING
                onDispose {
                    val wv = webViewRef
                    webViewRef = null
                    isPageReady = false
                    destroyWebViewGracefully(wv) {
                        VrmWebGlLeaseManager.markDisposed(leaseToken)
                    }
                }
            }

            key(leaseToken, reloadNonce) {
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
                                    "ready" -> {
                                        errorDetail = null
                                        VrmRenderStatus.READY
                                    }
                                    "error" -> {
                                        errorDetail = message.trim().ifBlank { "Bilinmeyen hata" }
                                        VrmRenderStatus.ERROR
                                    }
                                    else -> {
                                        errorDetail = null
                                        VrmRenderStatus.LOADING
                                    }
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

                                // Optional local acceleration if an identical .vrm file is bundled in assets/models/
                                val path = uri.path.orEmpty()
                                val isModelHost = uri.host == "cdn.jsdelivr.net" || uri.host == "raw.githubusercontent.com"
                                if (isModelHost && path.endsWith(".vrm", ignoreCase = true)) {
                                    val fileName = uri.lastPathSegment.orEmpty().lowercase()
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
                                            // Not bundled locally; let Chromium fetch remotely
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
                                errorDetail = "WebView render işlemi durdu"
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

                        val initialMode = if (isShowcaseMode) "showcase" else "companion"
                        val viewerUri = Uri.parse("$VIRTUAL_ORIGIN/vrm_viewer.html")
                            .buildUpon()
                            .appendQueryParameter("costumeId", costume.id)
                            .appendQueryParameter("modelUrl", costume.modelUrl)
                            .appendQueryParameter("fallbackUrl", costume.fallbackModelUrl)
                            .appendQueryParameter("mode", initialMode)
                            .appendQueryParameter("poseMode", poseMode.code)
                            .build()
                            .toString()
                        loadUrl(viewerUri)
                    }

                    webViewRef = webView
                    webView
                }
            )
            }
        }

        if (canMountWebView && renderStatus == VrmRenderStatus.LOADING) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(if (isShowcaseMode) 30.dp else 22.dp)
                    .testTag("vrm_loading_indicator"),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        } else if (canMountWebView && renderStatus == VrmRenderStatus.ERROR) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = {
                        errorDetail = null
                        renderStatus = VrmRenderStatus.LOADING
                        if (webViewRef != null && isPageReady) {
                            safeEvalJs("window.KotoBiVrm && window.KotoBiVrm.reloadModel();")
                        } else {
                            reloadNonce++
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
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

                val detail = errorDetail
                if (!detail.isNullOrBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .testTag("vrm_error_detail_text")
                    )
                }
            }
        }
    }
}
