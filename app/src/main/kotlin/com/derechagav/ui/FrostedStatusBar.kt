package com.derechagav.ui

import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Frosts the top of a page, behind the phone's clock and icons, so they can be read over whatever
 * scrolls there: the page shows through blurred, under a [tint] of its own color. It goes on the
 * whole page, background and all. [tint] is read only while drawing, so changing it doesn't redo
 * the page. Phones before Android 12 can't blur, so they get a stronger tint instead.
 */
@Composable
fun Modifier.frostedStatusBar(tint: () -> Color): Modifier {
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val page = rememberGraphicsLayer()
    val frost = rememberGraphicsLayer()
    return drawWithContent {
        page.record { this@drawWithContent.drawContent() }
        drawLayer(page)
        if (statusBar == 0) return@drawWithContent

        // A little taller than the status bar, to fade out below it with no edge.
        val strip = Size(size.width, statusBar * 1.25f)
        val blur = BLUR.toPx()
        // The blur is clear at its own edges, so it's done on a larger piece than the strip.
        val spare = 2 * blur
        frost.topLeft = IntOffset(-spare.roundToInt(), -spare.roundToInt())
        frost.renderEffect = BlurEffect(blur, blur)
        frost.record(size = IntSize((strip.width + 2 * spare).roundToInt(), (strip.height + 2 * spare).roundToInt())) {
            // The page has nothing past the screen's edges, so it's stretched to there underneath.
            scale(1 + 2 * spare / strip.width, pivot = Offset.Zero) { drawLayer(page) }
            translate(spare, spare) { drawLayer(page) }
            drawRect(tint(), alpha = TINT_ALPHA)
        }
        clipRect(bottom = strip.height) {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(strip.toRect(), Paint())
                drawLayer(frost)
                val fade = Brush.verticalGradient(0.7f to Color.Black, 1f to Color.Transparent, endY = strip.height)
                drawRect(fade, size = strip, blendMode = BlendMode.DstIn)
                canvas.restore()
            }
        }
    }
}

private val BLUR = 14.dp

/** Enough to read the clock over any picture. */
private val TINT_ALPHA = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.6f else 0.8f
