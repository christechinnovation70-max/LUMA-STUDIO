package com.luma.studio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luma.studio.core.geometry.CropRect
import com.luma.studio.ui.theme.LumaBackground

/** Simple dp size pair used for the fitted image rect. */
private data class DpSize2(val width: Dp, val height: Dp)

/**
 * The photo canvas.
 *
 * The bitmap is letterboxed with [ContentScale.Fit] inside the available space
 * and the crop overlay is positioned over the *rendered* image rect, so crop
 * coordinates stay correct whatever the aspect ratio or screen size.
 */
@Composable
fun PhotoCanvas(
    original: ImageBitmap?,
    preview: ImageBitmap?,
    showOriginal: Boolean,
    cropEnabled: Boolean,
    crop: CropRect,
    onCropChange: (CropRect) -> Unit,
    onCropChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = if (showOriginal) original else preview

    BoxWithConstraints(modifier = modifier.background(LumaBackground)) {
        if (image != null) {
            val fitted = remember(image.width, image.height, maxWidth, maxHeight) {
                fitSize(image.width, image.height, maxWidth, maxHeight)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(fitted.width, fitted.height),
            ) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                if (cropEnabled) {
                    CropOverlay(
                        canvasSize = fitted,
                        crop = crop,
                        onCropChange = onCropChange,
                        onCropChangeFinished = onCropChangeFinished,
                    )
                }
            }
        }
    }
}

/** Largest rect with the image's aspect ratio that fits inside the box. */
private fun fitSize(imageWidth: Int, imageHeight: Int, maxWidth: Dp, maxHeight: Dp): DpSize2 {
    if (imageWidth <= 0 || imageHeight <= 0 || maxWidth.value <= 0f || maxHeight.value <= 0f) {
        return DpSize2(maxWidth, maxHeight)
    }
    val imageAspect = imageWidth.toFloat() / imageHeight.toFloat()
    val boxAspect = maxWidth.value / maxHeight.value
    return if (imageAspect > boxAspect) {
        DpSize2(maxWidth, (maxWidth.value / imageAspect).dp)
    } else {
        DpSize2((maxHeight.value * imageAspect).dp, maxHeight)
    }
}

/**
 * Interactive crop surface: dimmed surround, rule-of-thirds grid, corner
 * brackets, drag-to-move and drag-corner-to-resize.
 *
 * All editing happens in normalised [CropRect] space, so the gesture is
 * resolution independent.
 */
@Composable
private fun BoxScope.CropOverlay(
    canvasSize: DpSize2,
    crop: CropRect,
    onCropChange: (CropRect) -> Unit,
    onCropChangeFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val handleSize = 30.dp
    val minCrop = 0.08f
    val width = canvasSize.width
    val height = canvasSize.height

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val left = crop.left * w
            val top = crop.top * h
            val right = crop.right * w
            val bottom = crop.bottom * h

            val scrim = Color.Black.copy(alpha = 0.55f)
            drawRect(scrim, Offset.Zero, Size(w, top))
            drawRect(scrim, Offset(0f, bottom), Size(w, h - bottom))
            drawRect(scrim, Offset(0f, top), Size(left, bottom - top))
            drawRect(scrim, Offset(right, top), Size(w - right, bottom - top))

            drawRect(
                color = Color.White,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 1.5f),
            )

            val grid = Color.White.copy(alpha = 0.35f)
            val thirdW = (right - left) / 3f
            val thirdH = (bottom - top) / 3f
            for (i in 1..2) {
                drawLine(grid, Offset(left + thirdW * i, top), Offset(left + thirdW * i, bottom), 1f)
                drawLine(grid, Offset(left, top + thirdH * i), Offset(right, top + thirdH * i), 1f)
            }

            val bracket = 22f
            val stroke = 3.5f
            fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                drawLine(Color.White, Offset(x, y), Offset(x + dx * bracket, y), stroke, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(x, y), Offset(x, y + dy * bracket), stroke, cap = StrokeCap.Round)
            }
            corner(left, top, 1f, 1f)
            corner(right, top, -1f, 1f)
            corner(left, bottom, 1f, -1f)
            corner(right, bottom, -1f, -1f)
        }

        // Drag inside the crop rect to move it.
        Box(
            modifier = Modifier
                .offset(x = width * crop.left, y = height * crop.top)
                .size(width * (crop.right - crop.left), height * (crop.bottom - crop.top))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            val dx = with(density) { amount.x.toDp() } / width
                            val dy = with(density) { amount.y.toDp() } / height
                            val shiftX = dx.coerceIn(-crop.left, 1f - crop.right)
                            val shiftY = dy.coerceIn(-crop.top, 1f - crop.bottom)
                            if (shiftX != 0f || shiftY != 0f) {
                                onCropChange(
                                    crop.copy(
                                        left = crop.left + shiftX,
                                        top = crop.top + shiftY,
                                        right = crop.right + shiftX,
                                        bottom = crop.bottom + shiftY,
                                    ),
                                )
                            }
                            change.consume()
                        },
                        onDragEnd = { onCropChangeFinished() },
                        onDragCancel = { onCropChangeFinished() },
                    )
                },
        )

        CornerHandle(
            modifier = Modifier.offset(
                x = width * crop.left - handleSize / 2,
                y = height * crop.top - handleSize / 2,
            ),
            onDrag = { dx, dy ->
                val nextLeft = (crop.left + dx / width).coerceIn(0f, crop.right - minCrop)
                val nextTop = (crop.top + dy / height).coerceIn(0f, crop.bottom - minCrop)
                onCropChange(crop.copy(left = nextLeft, top = nextTop))
            },
            onFinished = onCropChangeFinished,
        )
        CornerHandle(
            modifier = Modifier.offset(
                x = width * crop.right - handleSize / 2,
                y = height * crop.top - handleSize / 2,
            ),
            onDrag = { dx, dy ->
                val nextRight = (crop.right + dx / width).coerceIn(crop.left + minCrop, 1f)
                val nextTop = (crop.top + dy / height).coerceIn(0f, crop.bottom - minCrop)
                onCropChange(crop.copy(right = nextRight, top = nextTop))
            },
            onFinished = onCropChangeFinished,
        )
        CornerHandle(
            modifier = Modifier.offset(
                x = width * crop.left - handleSize / 2,
                y = height * crop.bottom - handleSize / 2,
            ),
            onDrag = { dx, dy ->
                val nextLeft = (crop.left + dx / width).coerceIn(0f, crop.right - minCrop)
                val nextBottom = (crop.bottom + dy / height).coerceIn(crop.top + minCrop, 1f)
                onCropChange(crop.copy(left = nextLeft, bottom = nextBottom))
            },
            onFinished = onCropChangeFinished,
        )
        CornerHandle(
            modifier = Modifier.offset(
                x = width * crop.right - handleSize / 2,
                y = height * crop.bottom - handleSize / 2,
            ),
            onDrag = { dx, dy ->
                val nextRight = (crop.right + dx / width).coerceIn(crop.left + minCrop, 1f)
                val nextBottom = (crop.bottom + dy / height).coerceIn(crop.top + minCrop, 1f)
                onCropChange(crop.copy(right = nextRight, bottom = nextBottom))
            },
            onFinished = onCropChangeFinished,
        )
    }
}

@Composable
private fun BoxScope.CornerHandle(
    modifier: Modifier,
    onDrag: (Dp, Dp) -> Unit,
    onFinished: () -> Unit,
) {
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .size(30.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, amount ->
                        onDrag(
                            with(density) { amount.x.toDp() },
                            with(density) { amount.y.toDp() },
                        )
                        change.consume()
                    },
                    onDragEnd = { onFinished() },
                    onDragCancel = { onFinished() },
                )
            },
    )
}
