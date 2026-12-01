package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Rounded Kotobi brand logo badge (`R.drawable.kotobi_logo`) with a warm cream/terracotta
 * stylized fallback and live root-coordinate reporting so the floating 3D companion can
 * detect and perch directly on its top edge (`data-perch-target="kotobi-logo"`).
 */
@Composable
fun KotobiLogoBadge(
    size: Dp = 38.dp,
    cornerRadius: Dp = 11.dp,
    onBoundsChanged: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val logoBitmap = remember(context) {
    try {
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 16
        }

        BitmapFactory.decodeResource(
            context.resources,
            R.drawable.kotobi_logo,
            options
        )?.asImageBitmap()
    } catch (_: Exception) {
        null
    }

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .size(size)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    onBoundsChanged?.invoke(coords.boundsInRoot())
                }
            }
            .testTag("kotobi_logo_perch_target"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        shadowElevation = 1.dp
    ) {
        if (logoBitmap != null) {
            Image(
                bitmap = logoBitmap,
                contentDescription = stringResource(R.string.kotobi_logo_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            // Cream & terracotta fallback monogram if image cannot be decoded
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "K",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.48f).sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
