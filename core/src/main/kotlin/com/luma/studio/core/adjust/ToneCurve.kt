package com.luma.studio.core.adjust

import com.luma.studio.core.color.ColorMath
import kotlin.math.pow

/**
 * Builds the 256-entry achromatic look-up table that encodes exposure,
 * brightness and contrast.
 *
 * Folding three sliders into one LUT is the single most important performance
 * decision in the engine: instead of evaluating three transfer functions per
 * channel per pixel, the render loop performs one array lookup per channel.
 *
 * The curve is applied in linear light, which is what makes exposure behave
 * like a camera and keeps highlights from clipping unnaturally:
 *
 * 1. `c = sRGB(v / 255)`
 * 2. `linear = sRGBToLinear(c)`
 * 3. `linear *= 2 ^ exposure`        (one stop per unit of exposure)
 * 4. `linear += brightness * 0.15`  (additive offset in linear light)
 * 5. `c' = linearToSRGB(linear)`
 * 6. `c' = (c' - 0.5) * (1 + contrast) + 0.5`
 */
object ToneCurve {

    const val LUT_SIZE = 256

    /** How many stops a full-scale exposure slider sweeps. */
    const val EXPOSURE_STOPS = 1f

    /** Additive linear-light offset for a full-scale brightness slider. */
    const val BRIGHTNESS_LINEAR_STEP = 0.15f

    fun build(exposure: Float, brightness: Float, contrast: Float): IntArray {
        val stops = exposure.coerceIn(Adjustments.MIN, Adjustments.MAX) * EXPOSURE_STOPS
        val multiplier = 2f.pow(stops)
        val offset = brightness.coerceIn(Adjustments.MIN, Adjustments.MAX) * BRIGHTNESS_LINEAR_STEP
        val contrastFactor = (1f + contrast.coerceIn(Adjustments.MIN, Adjustments.MAX)).coerceAtLeast(0f)

        val lut = IntArray(LUT_SIZE)
        for (i in 0 until LUT_SIZE) {
            val srgb = ColorMath.srgbToLinear(i / (LUT_SIZE - 1).toFloat())
            val exposed = srgb * multiplier + offset
            val contrasted = (ColorMath.linearToSrgb(exposed) - 0.5f) * contrastFactor + 0.5f
            lut[i] = ColorMath.clamp255(contrasted * ColorMath.CHANNEL_MAX)
        }
        return lut
    }

    /** Convenience for tests and for the highlight/shadow weighting helpers. */
    fun applyToChannel(lut: IntArray, channel: Int): Int = lut[channel.coerceIn(0, LUT_SIZE - 1)]
}
