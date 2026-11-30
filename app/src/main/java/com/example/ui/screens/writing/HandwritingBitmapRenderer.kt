package com.example.ui.screens.writing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize

data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

object HandwritingBitmapRenderer {

    private const val OUTPUT_SIZE = 512
    private const val PAPER_BG = 0xFFFFFDF9.toInt()
    private const val SUBTLE_GRID = 0xFFE8E0D2.toInt()

    fun renderToBitmap(
        strokes: List<DrawnStroke>,
        canvasSize: IntSize
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PAPER_BG)

        val srcWidth = canvasSize.width.coerceAtLeast(1).toFloat()
        val srcHeight = canvasSize.height.coerceAtLeast(1).toFloat()
        val scaleX = OUTPUT_SIZE / srcWidth
        val scaleY = OUTPUT_SIZE / srcHeight
        val avgScale = (scaleX + scaleY) / 2f

        // Faint crosshair so Vision can accurately judge centering without confusing guidelines for ink
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SUBTLE_GRID
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
        }
        val half = OUTPUT_SIZE / 2f
        canvas.drawLine(half, 24f, half, OUTPUT_SIZE - 24f, gridPaint)
        canvas.drawLine(24f, half, OUTPUT_SIZE - 24f, half, gridPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val scaledWidth = (stroke.widthPx * avgScale).coerceIn(6f, 44f)
            val argb = stroke.color.toArgb()

            if (stroke.points.size == 1) {
                dotPaint.color = argb
                val p = stroke.points.first()
                canvas.drawCircle(p.x * scaleX, p.y * scaleY, scaledWidth / 2f, dotPaint)
            } else {
                strokePaint.color = argb
                strokePaint.strokeWidth = scaledWidth
                val path = Path().apply {
                    val first = stroke.points.first()
                    moveTo(first.x * scaleX, first.y * scaleY)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.x * scaleX, pt.y * scaleY)
                    }
                }
                canvas.drawPath(path, strokePaint)
            }
        }

        return bitmap
    }
}
