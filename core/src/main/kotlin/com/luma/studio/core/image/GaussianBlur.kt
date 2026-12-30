package com.luma.studio.core.image

import com.luma.studio.core.color.ColorMath
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Separable Gaussian blur used by the sharpness control (unsharp masking) and
 * available to the app for preview effects.
 *
 * Two 1-D passes (horizontal then vertical) are O(2 * radius * pixels) instead
 * of O(radius^2 * pixels), which keeps the cost flat for a 5-tap kernel.
 */
object GaussianBlur {

    /** A 5-tap Gaussian, sigma 1.2 — plenty for unsharp masking. */
    val DEFAULT_RADIUS: Int = 2
    val DEFAULT_SIGMA: Float = 1.2f

    fun blur(
        image: PixelImage,
        radius: Int = DEFAULT_RADIUS,
        sigma: Float = DEFAULT_SIGMA,
    ): PixelImage {
        if (radius <= 0) return image.copy()
        val kernel = kernel(sigma, radius)
        val horizontal = blurHorizontal(image, kernel)
        return blurVertical(horizontal, kernel)
    }

    /** Normalised, symmetric Gaussian kernel of `2 * radius + 1` taps. */
    fun kernel(sigma: Float, radius: Int): FloatArray {
        require(radius >= 0) { "radius must be >= 0" }
        if (radius == 0) return floatArrayOf(1f)
        val s = if (sigma <= 0f) radius / 2f else sigma
        val size = 2 * radius + 1
        val out = FloatArray(size)
        var sum = 0f
        for (i in 0 until size) {
            val x = (i - radius).toFloat()
            val value = exp(-(x * x) / (2f * s * s))
            out[i] = value
            sum += value
        }
        for (i in 0 until size) out[i] /= sum
        return out
    }

    private fun blurHorizontal(image: PixelImage, kernel: FloatArray): PixelImage {
        val radius = kernel.size / 2
        val out = PixelImage.create(image.width, image.height)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until image.height) {
            val row = y * image.width
            for (x in 0 until image.width) {
                var a = 0f
                var r = 0f
                var g = 0f
                var b = 0f
                for (k in kernel.indices) {
                    val sx = (x + k - radius).coerceIn(0, image.width - 1)
                    val px = src[row + sx]
                    val w = kernel[k]
                    a += ColorMath.alpha(px) * w
                    r += ColorMath.red(px) * w
                    g += ColorMath.green(px) * w
                    b += ColorMath.blue(px) * w
                }
                dst[row + x] = ColorMath.argb(
                    ColorMath.clamp255(a),
                    ColorMath.clamp255(r),
                    ColorMath.clamp255(g),
                    ColorMath.clamp255(b),
                )
            }
        }
        return out
    }

    private fun blurVertical(image: PixelImage, kernel: FloatArray): PixelImage {
        val radius = kernel.size / 2
        val out = PixelImage.create(image.width, image.height)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                var a = 0f
                var r = 0f
                var g = 0f
                var b = 0f
                for (k in kernel.indices) {
                    val sy = (y + k - radius).coerceIn(0, image.height - 1)
                    val px = src[sy * image.width + x]
                    val w = kernel[k]
                    a += ColorMath.alpha(px) * w
                    r += ColorMath.red(px) * w
                    g += ColorMath.green(px) * w
                    b += ColorMath.blue(px) * w
                }
                dst[y * image.width + x] = ColorMath.argb(
                    ColorMath.clamp255(a),
                    ColorMath.clamp255(r),
                    ColorMath.clamp255(g),
                    ColorMath.clamp255(b),
                )
            }
        }
        return out
    }

    /** Absolute shift between two same-sized images, used by tests. */
    fun meanAbsoluteDifference(a: PixelImage, b: PixelImage): Float {
        require(a.width == b.width && a.height == b.height) { "Images must have equal size" }
        if (a.pixels.isEmpty()) return 0f
        var sum = 0L
        for (i in a.pixels.indices) {
            val p = a.pixels[i]
            val q = b.pixels[i]
            sum += abs(ColorMath.red(p) - ColorMath.red(q)) +
                abs(ColorMath.green(p) - ColorMath.green(q)) +
                abs(ColorMath.blue(p) - ColorMath.blue(q))
        }
        return sum.toFloat() / (a.pixels.size * 3)
    }
}
