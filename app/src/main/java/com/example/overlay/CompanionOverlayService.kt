package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.JapaneseSpeechHelper
import com.example.data.CompanionEngine
import com.example.data.CostumeCatalog
import com.example.model.CompanionMood
import com.example.model.UserProgressState
import java.io.ByteArrayInputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

private const val TAG = "CompanionOverlayService"
private const val CHANNEL_ID = "kotobi_overlay_channel"
private const val NOTIFICATION_ID = 4109
private const val TAP_WINDOW_MS = 350L
private const val VIRTUAL_ORIGIN = "https://kotobi.local"

/**
 * Android system-level floating 3D VRM companion service (`TYPE_APPLICATION_OVERLAY`).
 * Roams smoothly along screen edges outside KotoBi, supports dragging, and recognizes
 * 1 / 2 / 3 tap gestures (1: wave + bubble + Japanese TTS, 2: open KotoBi, 3: pop-out & return to app).
 */
class CompanionOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootContainer: FrameLayout? = null
    private var webView: WebView? = null
    private var speechBubble: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var speechHelper: JapaneseSpeechHelper
    private lateinit var companionEngine: CompanionEngine

    private var costumeId: String = CostumeCatalog.DEFAULT_COSTUME_ID
    private var mood: CompanionMood = CompanionMood.NEUTRAL
    private var streakDays: Int = 0
    private var poutDaysLeft: Int = 0
    private var roamingEnabled: Boolean = true
    private var isPageReady: Boolean = false
    private var isDragging: Boolean = false
    private var isPoppingOut: Boolean = false

    private var tapCount: Int = 0
    private var tapResolveRunnable: Runnable? = null
    private var hideBubbleRunnable: Runnable? = null

    // Roaming state
    private var roamTargetX: Float = 0f
    private var roamTargetY: Float = 0f
    private var roamMoving: Boolean = false
    private var roamPhaseEndMs: Long = 0L

    private val roamTickRunnable = object : Runnable {
        override fun run() {
            stepRoaming()
            handler.postDelayed(this, 33L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        speechHelper = JapaneseSpeechHelper(applicationContext)
        companionEngine = CompanionEngine(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        costumeId = intent?.getStringExtra(AndroidOverlayBridge.EXTRA_COSTUME_ID)
            ?: CostumeCatalog.DEFAULT_COSTUME_ID
        mood = CompanionMood.fromCode(intent?.getStringExtra(AndroidOverlayBridge.EXTRA_MOOD_CODE))
        streakDays = intent?.getIntExtra(AndroidOverlayBridge.EXTRA_STREAK_DAYS, 0) ?: 0
        poutDaysLeft = intent?.getIntExtra(AndroidOverlayBridge.EXTRA_POUT_DAYS, 0) ?: 0
        roamingEnabled = intent?.getBooleanExtra(AndroidOverlayBridge.EXTRA_ROAMING_ENABLED, true) ?: true

        if (!AndroidOverlayBridge.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()

        if (rootContainer == null) {
            attachOverlayWindow()
        } else {
            syncAvatarState()
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        detachOverlayWindow()
        speechHelper.shutdown()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPending = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "KotoBi Yüzen Karakter",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Uygulama dışında 3D Yuki karakterini göstermek için kullanılır"
            }
            nm.createNotificationChannel(channel)
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun attachOverlayWindow() {
        val wm = windowManager ?: return
        val dm = resources.displayMetrics
        val widthPx = dpToPx(164)
        val heightPx = dpToPx(272)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (dm.widthPixels - widthPx - dpToPx(14)).coerceAtLeast(0)
            y = (dm.heightPixels - heightPx - dpToPx(110)).coerceAtLeast(dpToPx(60))
        }
        layoutParams = params

        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val costume = CostumeCatalog.byId(costumeId)
        val wv = object : WebView(this) {
            override fun onTouchEvent(event: MotionEvent?): Boolean = false
        }.apply {
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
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
                            val stream = assets.open(assetPath)
                            val mime = if (assetPath.endsWith(".html")) "text/html" else "application/octet-stream"
                            WebResourceResponse(mime, "utf-8", 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), stream)
                        } catch (_: Exception) {
                            WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    isPageReady = true
                    syncAvatarState()
                }
            }
            val uri = Uri.parse("$VIRTUAL_ORIGIN/vrm_viewer.html")
                .buildUpon()
                .appendQueryParameter("costumeId", costume.id)
                .appendQueryParameter("modelUrl", costume.modelUrl)
                .appendQueryParameter("fallbackUrl", costume.fallbackModelUrl)
                .appendQueryParameter("mode", "companion")
                .appendQueryParameter("poseMode", "idle")
                .build()
                .toString()
            loadUrl(uri)
        }

        val wvLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ).apply {
            topMargin = dpToPx(24)
        }
        container.addView(wv, wvLp)

        val bubble = TextView(this).apply {
            visibility = View.GONE
            setTextColor(Color.parseColor("#2B2118"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dpToPx(10), dpToPx(6), dpToPx(10), dpToPx(6))
            maxLines = 2
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F5FAF6F0"))
                cornerRadius = dpToPx(12).toFloat()
                setStroke(dpToPx(1), Color.parseColor("#C85A3A"))
            }
        }
        val bubbleLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        )
        container.addView(bubble, bubbleLp)

        // Touch handler: drag + 1 / 2 / 3 tap detector (350ms window)
        var downRawX = 0f
        var downRawY = 0f
        var startParamX = 0
        var startParamY = 0
        var movedBeyondSlop = false
        val touchSlop = dpToPx(10).toFloat()

        container.setOnTouchListener { _, event ->
            if (isPoppingOut) return@setOnTouchListener true
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startParamX = params.x
                    startParamY = params.y
                    movedBeyondSlop = false
                    isDragging = true
                    evalJs("window.KotoBiVrm && window.KotoBiVrm.setPoseMode('idle');")
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!movedBeyondSlop && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                        movedBeyondSlop = true
                    }
                    if (movedBeyondSlop) {
                        val maxX = (dm.widthPixels - widthPx).coerceAtLeast(0)
                        val maxY = (dm.heightPixels - heightPx - dpToPx(36)).coerceAtLeast(dpToPx(32))
                        params.x = (startParamX + dx).roundToInt().coerceIn(0, maxX)
                        params.y = (startParamY + dy).roundToInt().coerceIn(dpToPx(32), maxY)
                        safeUpdateLayout()
                        val tilt = (dx / 120f).coerceIn(-1f, 1f)
                        evalJs("window.KotoBiVrm && window.KotoBiVrm.setDragTilt($tilt);")
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    evalJs("window.KotoBiVrm && window.KotoBiVrm.setDragTilt(0);")
                    if (!movedBeyondSlop && event.actionMasked == MotionEvent.ACTION_UP) {
                        registerTap()
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(container, params)
            rootContainer = container
            webView = wv
            speechBubble = bubble
            roamPhaseEndMs = System.currentTimeMillis() + 2500L
            handler.postDelayed(roamTickRunnable, 120L)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach overlay window", e)
            stopSelf()
        }
    }

    private fun registerTap() {
        tapCount = (tapCount + 1).coerceAtMost(3)
        tapResolveRunnable?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            val count = tapCount
            tapCount = 0
            when (count) {
                1 -> handleSingleTap()
                2 -> AndroidOverlayBridge.openKotobiApp(this)
                else -> handleTripleTapPopOut()
            }
        }
        tapResolveRunnable = r
        handler.postDelayed(r, TAP_WINDOW_MS)
    }

    private fun handleSingleTap() {
        val snapshot = UserProgressState(
            streakDays = streakDays,
            poutDaysLeft = poutDaysLeft,
            selectedCostumeId = costumeId
        )
        val greeting = companionEngine.getTapGreeting(snapshot)
        evalJs("window.KotoBiVrm && (window.KotoBiVrm.setLookAt(0, 0), window.KotoBiVrm.setEmotion('${greeting.emotion.code}'), window.KotoBiVrm.triggerWave());")
        showSpeechBubble(greeting.reply)
        if (greeting.japanesePhrase.isNotBlank()) {
            speechHelper.speakJapanese(greeting.japanesePhrase, 0.92f)
        }
    }

    private fun handleTripleTapPopOut() {
        if (isPoppingOut) return
        isPoppingOut = true
        val view = rootContainer
        if (view == null) {
            AndroidOverlayBridge.returnToAppAndHide(this)
            return
        }
        view.animate()
            .translationY(-dpToPx(24).toFloat())
            .scaleX(1.12f)
            .scaleY(1.12f)
            .setDuration(120L)
            .withEndAction {
                view.animate()
                    .translationY(dpToPx(12).toFloat())
                    .scaleX(0f)
                    .scaleY(0f)
                    .alpha(0f)
                    .setDuration(230L)
                    .withEndAction {
                        AndroidOverlayBridge.returnToAppAndHide(this)
                    }
                    .start()
            }
            .start()
    }

    private fun showSpeechBubble(text: String) {
        val bubble = speechBubble ?: return
        bubble.text = text
        bubble.visibility = View.VISIBLE
        hideBubbleRunnable?.let { handler.removeCallbacks(it) }
        val hide = Runnable { bubble.visibility = View.GONE }
        hideBubbleRunnable = hide
        handler.postDelayed(hide, 3_000L)
    }

    private fun stepRoaming() {
        val params = layoutParams ?: return
        if (!roamingEnabled || isDragging || isPoppingOut || !isPageReady) return

        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - params.width - dpToPx(8)).coerceAtLeast(dpToPx(8)).toFloat()
        val minY = dpToPx(80).toFloat()
        val maxY = (dm.heightPixels - params.height - dpToPx(70)).toFloat().coerceAtLeast(minY + 10f)

        val now = System.currentTimeMillis()
        if (!roamMoving) {
            if (now >= roamPhaseEndMs) {
                // Pick next edge/bottom roaming destination
                val pickEdge = Random.nextInt(3)
                roamTargetX = when (pickEdge) {
                    0 -> dpToPx(8).toFloat()
                    1 -> maxX
                    else -> Random.nextFloat() * (maxX - dpToPx(8)) + dpToPx(8)
                }
                roamTargetY = if (pickEdge == 2) {
                    maxY - Random.nextFloat() * dpToPx(70)
                } else {
                    minY + Random.nextFloat() * (maxY - minY)
                }
                roamMoving = true
                roamPhaseEndMs = now + Random.nextLong(4_000L, 7_500L)
                evalJs("window.KotoBiVrm && window.KotoBiVrm.setPoseMode('walk');")
            }
            return
        }

        val dx = roamTargetX - params.x
        val dy = roamTargetY - params.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist < dpToPx(6) || now >= roamPhaseEndMs) {
            roamMoving = false
            roamPhaseEndMs = now + Random.nextLong(2_000L, 4_000L)
            evalJs("window.KotoBiVrm && (window.KotoBiVrm.setPoseMode('idle'), window.KotoBiVrm.setWalkFacing(0));")
            return
        }

        val speedPx = dpToPx(3).toFloat()
        val step = minOf(speedPx, dist)
        params.x = (params.x + (dx / dist) * step).roundToInt().coerceIn(dpToPx(4), maxX.roundToInt())
        params.y = (params.y + (dy / dist) * step).roundToInt().coerceIn(minY.roundToInt(), maxY.roundToInt())
        safeUpdateLayout()

        if (abs(dx) > 4f) {
            val facing = (dx / maxOf(abs(dx), 1f)).coerceIn(-1f, 1f)
            evalJs("window.KotoBiVrm && window.KotoBiVrm.setWalkFacing($facing);")
        }
    }

    private fun syncAvatarState() {
        val costume = CostumeCatalog.byId(costumeId)
        val emotion = when (mood) {
            CompanionMood.POUTING -> "pout"
            CompanionMood.NEUTRAL -> "neutral"
            CompanionMood.FLIRTY -> "blush"
        }
        evalJs(
            "window.KotoBiVrm && (" +
                "window.KotoBiVrm.setCostume('${costume.id}', '${costume.modelUrl}', '${costume.fallbackModelUrl}'), " +
                "window.KotoBiVrm.setEmotion('$emotion')" +
                ");"
        )
    }

    private fun safeUpdateLayout() {
        val wm = windowManager ?: return
        val container = rootContainer ?: return
        val params = layoutParams ?: return
        try {
            wm.updateViewLayout(container, params)
        } catch (_: Exception) {
        }
    }

    private fun evalJs(script: String) {
        if (!isPageReady) return
        try {
            webView?.evaluateJavascript(script, null)
        } catch (_: Exception) {
        }
    }

    private fun detachOverlayWindow() {
        val container = rootContainer
        rootContainer = null
        val wv = webView
        webView = null
        isPageReady = false

        var finalized = false
        fun finishDetach() {
            if (finalized) return
            finalized = true
            try {
                wv?.stopLoading()
                wv?.onPause()
                wv?.loadUrl("about:blank")
                (wv?.parent as? ViewGroup)?.removeView(wv)
                wv?.removeAllViews()
                wv?.destroy()
            } catch (_: Exception) {
            }
            try {
                if (container != null) {
                    windowManager?.removeView(container)
                }
            } catch (_: Exception) {
            }
        }

        if (wv != null) {
            try {
                wv.evaluateJavascript("window.KotoBiVrm && window.KotoBiVrm.dispose();") {
                    handler.post { finishDetach() }
                }
                handler.postDelayed({ finishDetach() }, 90L)
            } catch (_: Exception) {
                finishDetach()
            }
        } else {
            finishDetach()
        }
    }

    private fun dpToPx(dp: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), resources.displayMetrics).roundToInt()
}
