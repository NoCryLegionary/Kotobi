package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.WritingCharacter
import com.example.model.WritingEvaluationResult
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

/**
 * 100% offline, pixel-based handwriting accuracy evaluator.
 * Compares the user's drawn strokes against a rasterized template of the target character
 * on a normalized 160x160 grid to compute an instant 0-100 accuracy score and Turkish feedback.
 */
class LocalHandwritingEvaluator(private val context: Context) {

    private val cachedTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_jp) }.getOrNull()
            ?: Typeface.DEFAULT
    }

    fun evaluate(
        strokes: List<DrawnStroke>,
        canvasSize: IntSize,
        guideTextSizePx: Float,
        target: WritingCharacter
    ): WritingEvaluationResult {
        if (strokes.isEmpty()) {
            return WritingEvaluationResult(
                score = 0,
                balanceComment = "Tuvalde henüz çizilmiş bir vuruş bulunmuyor.",
                strokeTips = listOf("Kılavuz çizgilerini takip ederek karakteri çizip tekrar kontrol et."),
                encouragement = "İlk vuruşla başla, harika gideceksin!"
            )
        }

        val srcWidth = canvasSize.width.coerceAtLeast(1).toFloat()
        val srcHeight = canvasSize.height.coerceAtLeast(1).toFloat()
        val scaleX = GRID_SIZE / srcWidth
        val scaleY = GRID_SIZE / srcHeight
        val avgScale = (scaleX + scaleY) / 2f

        val templateBitmap = Bitmap.createBitmap(GRID_SIZE, GRID_SIZE, Bitmap.Config.ARGB_8888)
        val userBitmap = Bitmap.createBitmap(GRID_SIZE, GRID_SIZE, Bitmap.Config.ARGB_8888)

        try {
            // 1. Render target character template centered identically to the on-screen trace guide
            val templateCanvas = Canvas(templateBitmap)
            val scaledGuideSize = if (guideTextSizePx > 0f) {
                (guideTextSizePx * avgScale).coerceIn(GRID_SIZE * 0.42f, GRID_SIZE * 0.86f)
            } else {
                GRID_SIZE * 0.62f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.BLACK
                typeface = cachedTypeface
                textSize = scaledGuideSize
                textAlign = Paint.Align.CENTER
            }
            val fm = textPaint.fontMetrics
            val baselineY = (GRID_SIZE / 2f) - (fm.ascent + fm.descent) / 2f
            templateCanvas.drawText(target.character, GRID_SIZE / 2f, baselineY, textPaint)

            // 2. Render user's strokes onto matching 160x160 grid (without notebook grid lines)
            val userCanvas = Canvas(userBitmap)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.BLACK
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.BLACK
                style = Paint.Style.FILL
            }

            strokes.forEach { stroke ->
                if (stroke.points.isEmpty()) return@forEach
                val scaledWidth = (stroke.widthPx * avgScale).coerceIn(5f, 20f)
                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    userCanvas.drawCircle(p.x * scaleX, p.y * scaleY, scaledWidth / 2f, dotPaint)
                } else {
                    strokePaint.strokeWidth = scaledWidth
                    val path = Path().apply {
                        val first = stroke.points.first()
                        moveTo(first.x * scaleX, first.y * scaleY)
                        for (i in 1 until stroke.points.size) {
                            val pt = stroke.points[i]
                            lineTo(pt.x * scaleX, pt.y * scaleY)
                        }
                    }
                    userCanvas.drawPath(path, strokePaint)
                }
            }

            // 3. Extract binary masks and bounding/centroid statistics
            val totalPixels = GRID_SIZE * GRID_SIZE
            val templatePixels = IntArray(totalPixels)
            val userPixels = IntArray(totalPixels)
            templateBitmap.getPixels(templatePixels, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)
            userBitmap.getPixels(userPixels, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)

            val templateMask = BooleanArray(totalPixels)
            val userMask = BooleanArray(totalPixels)

            val templateStats = extractMaskAndStats(templatePixels, templateMask)
            val userStats = extractMaskAndStats(userPixels, userMask)

            if (templateStats.count == 0 || userStats.count == 0) {
                return WritingEvaluationResult(
                    score = 0,
                    balanceComment = "Çizim algılanamadı; biraz daha belirgin vuruşlar çizmeyi dene.",
                    strokeTips = listOf("Karakteri karenin ortasına doğru net çizgilerle çiz."),
                    encouragement = "Tekrar deneyelim!"
                )
            }

            // 4. Compute soft overlap (tolerance = 7px) and fine overlap (tolerance = 3px)
            val softTemplateDilated = dilateSeparable(templateMask, SOFT_RADIUS)
            val softUserDilated = dilateSeparable(userMask, SOFT_RADIUS)
            val (softRecall, softPrecision, softF1) = computeOverlap(
                templateMask = templateMask,
                userMask = userMask,
                dilatedTemplate = softTemplateDilated,
                dilatedUser = softUserDilated,
                templateCount = templateStats.count,
                userCount = userStats.count
            )

            val fineTemplateDilated = dilateSeparable(templateMask, FINE_RADIUS)
            val fineUserDilated = dilateSeparable(userMask, FINE_RADIUS)
            val (_, _, fineF1) = computeOverlap(
                templateMask = templateMask,
                userMask = userMask,
                dilatedTemplate = fineTemplateDilated,
                dilatedUser = fineUserDilated,
                templateCount = templateStats.count,
                userCount = userStats.count
            )

            // 5. Combine pixel accuracy with stroke count alignment
            val strokeDiff = abs(strokes.size - target.strokes)
            val strokeAlignment = (1f - strokeDiff.toFloat() / (target.strokes.coerceAtLeast(1) + 2f))
                .coerceIn(0.45f, 1f)

            val rawPixelScore = (softF1 * 0.72f + fineF1 * 0.28f) * 100f
            var finalScore = (rawPixelScore * (0.82f + 0.18f * strokeAlignment)).roundToInt()

            // Guard against tiny dots getting inflated precision
            if (userStats.count < 25) {
                finalScore = min(finalScore, 15)
            }
            finalScore = finalScore.coerceIn(0, 100)

            return buildTurkishFeedback(
                score = finalScore,
                recallPct = (softRecall * 100f).roundToInt(),
                precisionPct = (softPrecision * 100f).roundToInt(),
                drawnStrokes = strokes.size,
                target = target,
                templateStats = templateStats,
                userStats = userStats
            )
        } finally {
            templateBitmap.recycle()
            userBitmap.recycle()
        }
    }

    private data class MaskStats(
        val count: Int,
        val centerX: Float,
        val centerY: Float,
        val width: Float,
        val height: Float
    )

    private fun extractMaskAndStats(pixels: IntArray, outMask: BooleanArray): MaskStats {
        var count = 0
        var sumX = 0L
        var sumY = 0L
        var minX = GRID_SIZE
        var maxX = 0
        var minY = GRID_SIZE
        var maxY = 0

        for (y in 0 until GRID_SIZE) {
            val rowOffset = y * GRID_SIZE
            for (x in 0 until GRID_SIZE) {
                val idx = rowOffset + x
                val alpha = (pixels[idx] ushr 24) and 0xFF
                if (alpha > ALPHA_THRESHOLD) {
                    outMask[idx] = true
                    count++
                    sumX += x
                    sumY += y
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (count == 0) {
            return MaskStats(0, GRID_SIZE / 2f, GRID_SIZE / 2f, 0f, 0f)
        }
        return MaskStats(
            count = count,
            centerX = sumX.toFloat() / count,
            centerY = sumY.toFloat() / count,
            width = (maxX - minX + 1).toFloat(),
            height = (maxY - minY + 1).toFloat()
        )
    }

    /**
     * Fast O(N) 2-pass separable morphological dilation on GRID_SIZE x GRID_SIZE boolean mask.
     */
    private fun dilateSeparable(mask: BooleanArray, radius: Int): BooleanArray {
        val horizontal = BooleanArray(mask.size)
        for (y in 0 until GRID_SIZE) {
            val row = y * GRID_SIZE
            var run = 0
            for (x in 0 until GRID_SIZE) {
                if (mask[row + x]) run = radius + 1
                if (run > 0) {
                    horizontal[row + x] = true
                    run--
                }
            }
            run = 0
            for (x in GRID_SIZE - 1 downTo 0) {
                if (mask[row + x]) run = radius + 1
                if (run > 0) {
                    horizontal[row + x] = true
                    run--
                }
            }
        }

        val result = BooleanArray(mask.size)
        for (x in 0 until GRID_SIZE) {
            var run = 0
            for (y in 0 until GRID_SIZE) {
                val idx = y * GRID_SIZE + x
                if (horizontal[idx]) run = radius + 1
                if (run > 0) {
                    result[idx] = true
                    run--
                }
            }
            run = 0
            for (y in GRID_SIZE - 1 downTo 0) {
                val idx = y * GRID_SIZE + x
                if (horizontal[idx]) run = radius + 1
                if (run > 0) {
                    result[idx] = true
                    run--
                }
            }
        }
        return result
    }

    private fun computeOverlap(
        templateMask: BooleanArray,
        userMask: BooleanArray,
        dilatedTemplate: BooleanArray,
        dilatedUser: BooleanArray,
        templateCount: Int,
        userCount: Int
    ): Triple<Float, Float, Float> {
        var coveredTemplate = 0
        var validUser = 0
        for (i in templateMask.indices) {
            if (templateMask[i] && dilatedUser[i]) coveredTemplate++
            if (userMask[i] && dilatedTemplate[i]) validUser++
        }
        val recall = coveredTemplate.toFloat() / templateCount.coerceAtLeast(1)
        val precision = validUser.toFloat() / userCount.coerceAtLeast(1)
        val f1 = if (recall + precision > 0f) {
            (2f * recall * precision) / (recall + precision)
        } else {
            0f
        }
        return Triple(recall, precision, f1)
    }

    private fun buildTurkishFeedback(
        score: Int,
        recallPct: Int,
        precisionPct: Int,
        drawnStrokes: Int,
        target: WritingCharacter,
        templateStats: MaskStats,
        userStats: MaskStats
    ): WritingEvaluationResult {
        val dx = (userStats.centerX - templateStats.centerX) / GRID_SIZE
        val dy = (userStats.centerY - templateStats.centerY) / GRID_SIZE
        val templateSpan = max(templateStats.width, templateStats.height).coerceAtLeast(1f)
        val userSpan = max(userStats.width, userStats.height).coerceAtLeast(1f)
        val sizeRatio = userSpan / templateSpan

        val positionHint = when {
            dx > 0.08f -> "sağa"
            dx < -0.08f -> "sola"
            dy > 0.08f -> "aşağı"
            dy < -0.08f -> "yukarı"
            else -> null
        }

        val balanceComment = when {
            sizeRatio < 0.72f ->
                "Çizimin hedef şablona göre biraz küçük kalmış; kare defter alanını biraz daha doldurabilirsin."
            sizeRatio > 1.28f ->
                "Çizimin şablondan biraz geniş taşmış; çizgileri kesikli eksen etrafında daha toplu tutmayı dene."
            positionHint != null ->
                "Karakterin genel formu anlaşılır, ancak merkez eksene göre hafifçe $positionHint kaymış görünüyor."
            score >= 80 ->
                "Karakter kare defterin merkezine çok güzel oturmuş, oranlar ve genel denge oldukça başarılı."
            score >= 60 ->
                "Genel yerleşim ve oranlar iyi; birkaç çizgiyi kılavuz eksene biraz daha yaklaştırırsan kusursuz olacak."
            else ->
                "Karakterin oranları hedef şablondan uzaklaşmış; kılavuz izini açarak ana hatların yerini tekrar inceleyebilirsin."
        }

        val tips = mutableListOf<String>()
        tips.add("Şablon örtüşme oranı: %$recallPct kapsama, %$precisionPct çizgi isabeti.")

        when {
            drawnStrokes == target.strokes ->
                tips.add("Vuruş sayısı tam isabet (${target.strokes} / ${target.strokes} vuruş).")
            drawnStrokes < target.strokes ->
                tips.add("Hedef karakter ${target.strokes} vuruşlu; sen $drawnStrokes vuruş çizdin. Eksik kalan çizgileri tamamlamayı dene.")
            else ->
                tips.add("Hedef karakter ${target.strokes} vuruşlu; sen $drawnStrokes vuruş çizdin. Bazı çizgileri tek akıcı hamlede birleştirebilirsin.")
        }

        if (recallPct < 65) {
            tips.add("Kılavuzdaki bazı çizgiler boş kalmış; karakterin tüm kollarını ve köşelerini tamamlamaya dikkat et.")
        } else if (precisionPct < 65) {
            tips.add("Şablon dışına taşan çizgiler var; fırçayı daha kontrollü hareket ettirerek isabetini artırabilirsin.")
        }

        val encouragement = when {
            score >= 85 -> "Harika iş! '${target.character}' karakterini çok dengeli ve akıcı çizdin."
            score >= 60 -> "Güzel ilerleme! Pratik kaydedildi, bir tur daha çizerek çizgilerini keskinleştirebilirsin."
            score >= 40 -> "İyi başlangıç! Kılavuz izini takip ederek bir kez daha denersen puanın hızla yükselecek."
            else -> "Sorun değil, el alışkanlığı tekrar ettikçe oturur. Kılavuzu açık tutup yavaşça üzerinden geçebilirsin."
        }

        return WritingEvaluationResult(
            score = score,
            balanceComment = balanceComment,
            strokeTips = tips,
            encouragement = encouragement
        )
    }

    companion object {
        private const val GRID_SIZE = 160
        private const val ALPHA_THRESHOLD = 60
        private const val SOFT_RADIUS = 7
        private const val FINE_RADIUS = 3
    }
}
