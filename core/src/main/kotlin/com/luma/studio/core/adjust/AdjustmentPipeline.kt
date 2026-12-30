package com.luma.studio.core.adjust

import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.color.ColorMatrix4
import com.luma.studio.core.edit.EditState
import com.luma.studio.core.filter.FilterEngine
import com.luma.studio.core.filter.FilterRepository
import com.luma.studio.core.geometry.Transform
import com.luma.studio.core.image.GaussianBlur
import com.luma.studio.core.image.PixelImage

/**
 * The render pipeline: the only place where an [EditState] becomes pixels.
 *
 * Design notes (the "efficient image processing" requirement):
 *  - Exposure, brightness and contrast are folded into a single 256-entry LUT,
 *    so a pixel costs three array lookups instead of three transfer functions.
 *  - Saturation, warmth and tint are folded into one 4x5 colour matrix, so a
 *    pixel costs nine multiply-adds.
 *  - Highlights and shadows are luma-weighted; the weights are cheap
 *    quadratic falloffs of the source luminance.
 *  - Sharpness is a single unsharp pass, only when the slider is non-zero.
 *  - Identity edits short-circuit to a copy, so "no edits" is bit-exact.
 */
object AdjustmentPipeline {

    /** Peak gain applied at a fully white pixel for a full-scale shadow slider. */
    const val SHADOW_STRENGTH = 0.55f

    /** Peak gain applied at a fully white pixel for a full-scale highlight slider. */
    const val HIGHLIGHT_STRENGTH = 0.50f

    /** Unsharp-mask gain applied at full scale. */
    const val SHARPNESS_STRENGTH = 1.0f

    fun render(source: PixelImage, state: EditState): PixelImage {
        if (state.isDefault) return source.copy()
        val geometric = Transform.apply(source, state.geometry)
        return renderTone(geometric, state.adjustments)
    }

    /**
     * Pixel adjustments only, with geometry already applied.
     * Exposed separately so the UI can preview a crop without re-running tone.
     */
    fun renderTone(source: PixelImage, adjustments: Adjustments): PixelImage {
        val preset = FilterRepository.byId(adjustments.filterId)
        val effective = FilterEngine.effectiveAdjustments(preset, adjustments)

        if (effective.isIdentity) return source.copy()

        val toneLut = ToneCurve.build(effective.exposure, effective.brightness, effective.contrast)
        val matrix = buildColorMatrix(effective.saturation, effective.warmth, effective.tint)
        val grade = FilterEngine.grade(preset)
        val combined = if (grade != null) matrix * grade else matrix

        val out = renderPixels(source, toneLut, combined, effective.shadows, effective.highlights)
        return if (effective.sharpness != 0f) sharpen(out, effective.sharpness) else out
    }

    /**
     * Core per-pixel loop. Package visible for tests, which assert on the
     * exact channel maths rather than on a whole rendered image.
     */
    internal fun renderPixels(
        source: PixelImage,
        toneLut: IntArray,
        matrix: ColorMatrix4,
        shadows: Float,
        highlights: Float,
    ): PixelImage {
        val out = PixelImage.create(source.width, source.height)
        val src = source.pixels
        val dst = out.pixels
        val m = matrix.values

        for (i in src.indices) {
            val pixel = src[i]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha == 0) {
                dst[i] = 0
                continue
            }

            val r0 = (pixel ushr 16) and 0xFF
            val g0 = (pixel ushr 8) and 0xFF
            val b0 = pixel and 0xFF

            val luma = (0.2126f * r0 + 0.7152f * g0 + 0.0722f * b0) / ColorMath.CHANNEL_MAX
            val shadowWeight = (1f - luma) * (1f - luma)
            val highlightWeight = luma * luma
            val offset = (
                shadows * SHADOW_STRENGTH * shadowWeight +
                    highlights * HIGHLIGHT_STRENGTH * highlightWeight
                ) * ColorMath.CHANNEL_MAX

            val r = toneLut[r0] + offset
            val g = toneLut[g0] + offset
            val b = toneLut[b0] + offset

            val rr = m[0] * r + m[1] * g + m[2] * b + m[4]
            val gg = m[5] * r + m[6] * g + m[7] * b + m[9]
            val bb = m[10] * r + m[11] * g + m[12] * b + m[14]

            dst[i] = ColorMath.argb(
                alpha,
                ColorMath.clamp255(rr),
                ColorMath.clamp255(gg),
                ColorMath.clamp255(bb),
            )
        }
        return out
    }

    /**
     * Builds the combined saturation / warmth / tint matrix.
     * Order: saturation, then warmth, then tint.
     */
    fun buildColorMatrix(saturation: Float, warmth: Float, tint: Float): ColorMatrix4 {
        var matrix = ColorMatrix4.saturation(1f + saturation.coerceIn(Adjustments.MIN, Adjustments.MAX))
        matrix = ColorMatrix4.warmth(warmth) * matrix
        matrix = ColorMatrix4.tint(tint) * matrix
        return matrix
    }

    /**
     * Unsharp mask. Positive [amount] sharpens, negative softens.
     */
    fun sharpen(image: PixelImage, amount: Float): PixelImage {
        val clamped = amount.coerceIn(Adjustments.MIN, Adjustments.MAX)
        if (clamped == 0f) return image.copy()

        val blurred = GaussianBlur.blur(image, GaussianBlur.DEFAULT_RADIUS, GaussianBlur.DEFAULT_SIGMA)
        val out = PixelImage.create(image.width, image.height)
        val src = image.pixels
        val blur = blurred.pixels
        val dst = out.pixels
        val gain = clamped * SHARPNESS_STRENGTH

        for (i in src.indices) {
            val pixel = src[i]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha == 0) {
                dst[i] = 0
                continue
            }
            val blurredPixel = blur[i]
            dst[i] = ColorMath.argb(
                alpha,
                ColorMath.clamp255(ColorMath.red(pixel) + gain * (ColorMath.red(pixel) - ColorMath.red(blurredPixel))),
                ColorMath.clamp255(ColorMath.green(pixel) + gain * (ColorMath.green(pixel) - ColorMath.green(blurredPixel))),
                ColorMath.clamp255(ColorMath.blue(pixel) + gain * (ColorMath.blue(pixel) - ColorMath.blue(blurredPixel))),
            )
        }
        return out
    }
}
