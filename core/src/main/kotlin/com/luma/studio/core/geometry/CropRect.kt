package com.luma.studio.core.geometry

import kotlin.math.max
import kotlin.math.min

/**
 * Normalised crop rectangle in image space: (0,0) is the top-left corner and
 * (1,1) the bottom-right corner.
 *
 * Normalising keeps the crop independent of the rendered resolution, so a crop
 * chosen on a 1600 px preview is pixel-perfect when re-applied at full
 * resolution for export.
 */
data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {

    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val area: Float get() = width * height

    /** A crop must cover at least one pixel to be usable. */
    val isValid: Boolean get() = width > 0f && height > 0f

    /** Swaps inverted edges so the rect is well formed. */
    fun normalized(): CropRect = CropRect(
        left = min(left, right),
        top = min(top, bottom),
        right = max(left, right),
        bottom = max(top, bottom),
    )

    /** Constrains every edge to the unit square. */
    fun coerced(): CropRect = CropRect(
        left = left.coerceIn(0f, 1f),
        top = top.coerceIn(0f, 1f),
        right = right.coerceIn(0f, 1f),
        bottom = bottom.coerceIn(0f, 1f),
    ).normalized()

    /** Scales the rect by [factor] around its centre, keeping it in range. */
    fun scaled(factor: Float): CropRect {
        if (factor == 1f) return this
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val halfW = width / 2f * factor
        val halfH = height / 2f * factor
        return CropRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH).coerced()
    }

    override fun toString(): String =
        "CropRect(%.4f, %.4f, %.4f, %.4f)".format(left, top, right, bottom)

    companion object {
        /** The whole image: no cropping at all. */
        val FULL: CropRect = CropRect(0f, 0f, 1f, 1f)
    }
}
