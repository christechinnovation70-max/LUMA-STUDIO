package com.luma.studio.core.image

import com.luma.studio.core.color.ColorMath
import kotlin.math.roundToInt

/**
 * Bilinear resampling used to build previews and filter thumbnails.
 *
 * The editor never edits the full-resolution decode: it decodes a bounded
 * preview for the on-screen canvas and only touches the original when the user
 * exports. [downscale] is the single entry point for that.
 */
object ImageScaler {

    /**
     * Returns [image] unchanged when its long edge already fits inside
     * [maxEdge]; otherwise scales it down so the long edge equals [maxEdge].
     */
    fun downscale(image: PixelImage, maxEdge: Int): PixelImage {
        require(maxEdge > 0) { "maxEdge must be positive" }
        val longEdge = maxOf(image.width, image.height)
        if (longEdge <= maxEdge) return image.copy()
        val scale = maxEdge.toFloat() / longEdge
        val targetWidth = (image.width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (image.height * scale).roundToInt().coerceAtLeast(1)
        return scale(image, targetWidth, targetHeight)
    }

    /** Exact-size bilinear resample. */
    fun scale(image: PixelImage, targetWidth: Int, targetHeight: Int): PixelImage {
        require(targetWidth > 0 && targetHeight > 0) { "target size must be positive" }
        if (targetWidth == image.width && targetHeight == image.height) return image.copy()

        val out = PixelImage.create(targetWidth, targetHeight)
        val src = image.pixels
        val dst = out.pixels
        val xRatio = image.width.toFloat() / targetWidth
        val yRatio = image.height.toFloat() / targetHeight

        for (y in 0 until targetHeight) {
            val srcY = (y + 0.5f) * yRatio - 0.5f
            val y0 = srcY.toInt().coerceIn(0, image.height - 1)
            val y1 = (y0 + 1).coerceIn(0, image.height - 1)
            val fy = (srcY - y0).coerceIn(0f, 1f)
            for (x in 0 until targetWidth) {
                val srcX = (x + 0.5f) * xRatio - 0.5f
                val x0 = srcX.toInt().coerceIn(0, image.width - 1)
                val x1 = (x0 + 1).coerceIn(0, image.width - 1)
                val fx = (srcX - x0).coerceIn(0f, 1f)

                val p00 = src[y0 * image.width + x0]
                val p10 = src[y0 * image.width + x1]
                val p01 = src[y1 * image.width + x0]
                val p11 = src[y1 * image.width + x1]

                val w00 = (1 - fx) * (1 - fy)
                val w10 = fx * (1 - fy)
                val w01 = (1 - fx) * fy
                val w11 = fx * fy

                val a = ColorMath.alpha(p00) * w00 + ColorMath.alpha(p10) * w10 +
                    ColorMath.alpha(p01) * w01 + ColorMath.alpha(p11) * w11
                val r = ColorMath.red(p00) * w00 + ColorMath.red(p10) * w10 +
                    ColorMath.red(p01) * w01 + ColorMath.red(p11) * w11
                val g = ColorMath.green(p00) * w00 + ColorMath.green(p10) * w10 +
                    ColorMath.green(p01) * w01 + ColorMath.green(p11) * w11
                val b = ColorMath.blue(p00) * w00 + ColorMath.blue(p10) * w10 +
                    ColorMath.blue(p01) * w01 + ColorMath.blue(p11) * w11

                dst[y * targetWidth + x] = ColorMath.argb(
                    ColorMath.clamp255(a),
                    ColorMath.clamp255(r),
                    ColorMath.clamp255(g),
                    ColorMath.clamp255(b),
                )
            }
        }
        return out
    }
}
