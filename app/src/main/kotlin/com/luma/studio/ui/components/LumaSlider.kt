package com.luma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.onSizeChanged
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luma.studio.ui.theme.LumaAccent
import com.luma.studio.ui.theme.LumaOutline
import kotlin.math.roundToInt

/**
 * iOS-style slider: a thin rounded track, an accent fill up to the knob, a
 * centre tick for bipolar adjustments, and a large touch target.
 *
 * Dragging is *relative*: the value changes by the distance travelled, which is
 * how the Photos app behaves and prevents the knob from jumping on touch.
 * A tap jumps straight to the tapped position.
 */
@Composable
fun LumaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -1f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    onDragStarted: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val range: Float = valueRange.endInclusive - valueRange.start
    val fraction = if (range == 0f) 0f else ((value - valueRange.start) / range).coerceIn(0f, 1f)

    var dragBaseValue by remember { mutableFloatStateOf(value) }
    var dragBaseX by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    val knobSize: Dp = 24.dp
    val density = LocalDensity.current
    val knobPx = with(density) { knobSize.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat()
                    if (width > 0f) {
                        val f = (offset.x / width).coerceIn(0f, 1f)
                        onDragStarted?.invoke()
                        onValueChange(valueRange.start + f * range)
                        onValueChangeFinished?.invoke()
                    }
                }
            }
            .pointerInput(valueRange, onValueChange, onValueChangeFinished, onDragStarted) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onDragStarted?.invoke()
                        dragBaseValue = value
                        dragBaseX = offset.x
                    },
                    onHorizontalDrag = { change, _ ->
                        val width = size.width.toFloat()
                        if (width > 0f) {
                            val delta = (change.position.x - dragBaseX) / width * range
                            val target = (dragBaseValue + delta).coerceIn(
                                valueRange.start,
                                valueRange.endInclusive,
                            )
                            if (target != value) onValueChange(target)
                        }
                        change.consume()
                    },
                    onDragEnd = { if (enabled) onValueChangeFinished?.invoke() },
                    onDragCancel = { if (enabled) onValueChangeFinished?.invoke() },
                )
            },
    ) {
        // Track.
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(3.dp)
                .background(LumaOutline, RoundedCornerShape(2.dp)),
        )
        // Filled portion.
        if (fraction > 0f) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(LumaAccent, RoundedCornerShape(2.dp)),
            )
        }
        // Centre tick for bipolar sliders.
        if (valueRange.start < 0f && valueRange.endInclusive > 0f) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(width = 2.dp, height = 12.dp)
                    .background(LumaOutline, RoundedCornerShape(1.dp)),
            )
        }
        // Knob.
        val maxX = (trackWidthPx - knobPx).coerceAtLeast(0f)
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { androidx.compose.ui.unit.IntOffset((fraction * maxX).roundToInt(), 0) }
                .size(knobSize)
                .shadow(elevation = 3.dp, shape = CircleShape, ambientColor = Color.Black)
                .background(Color.White, CircleShape),
        )
    }
}
