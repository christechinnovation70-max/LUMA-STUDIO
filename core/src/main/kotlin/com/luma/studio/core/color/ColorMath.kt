package com.luma.studio.core.color

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Small, dependency free colour helpers shared by every adjustment.
 *
 * All channel values are 8-bit (0..255) unless a function explicitly says it
 * works in normalised (0..1) space.
 */
object ColorMath {

    const val CHANNEL_MAX: Float = 255f

    fun alpha(argb: Int): Int = (argb ushr 24) and 0xFF
    fun red(argb: Int): Int = (argb ushr 16) and 0xFF
    fun green(argb: Int): Int = (argb ushr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF

    /** Packs clamped channels into an ARGB integer. */
    fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a.coerceIn(0, 255) shl 24) or
            (r.coerceIn(0, 255) shl 16) or
            (g.coerceIn(0, 255) shl 8) or
            b.coerceIn(0, 255)

    /**
     * sRGB electro-optical transfer function: 8-bit sRGB -> linear light.
     * Uses the exact IEC 61966-2-1 piecewise curve.
     */
    fun srgbToLinear(value: Float): Float {
        val v = value.coerceIn(0f, 1f)
        return if (v <= 0.04045f) {
            v / 12.92f
        } else {
            ((v + 0.055f) / 1.055f).pow(2.4f)
        }
    }

    /** Inverse of [srgbToLinear]: linear light -> 8-bit sRGB. */
    fun linearToSrgb(value: Float): Float {
        val v = value.coerceIn(0f, 1f)
        return if (v <= 0.0031308f) {
            v * 12.92f
        } else {
            1.055f * v.pow(1f / 2.4f) - 0.055f
        }
    }

    /** Rec. 709 relative luminance of an 8-bit colour, returned in 0..255. */
    fun luminance(r: Int, g: Int, b: Int): Float =
        0.2126f * r + 0.7152f * g + 0.0722f * b

    /** Rounds and clamps a float channel to the 0..255 range. */
    fun clamp255(value: Float): Int = value.roundToInt().coerceIn(0, 255)

    fun clamp(value: Float, low: Float, high: Float): Float = value.coerceIn(low, high)

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /** Classic Hermite smooth-step, used for highlight/shadow weighting. */
    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** Integer channel interpolation with clamping. */
    fun lerpChannel(a: Int, b: Int, t: Float): Int =
        (a + (b - a) * t).roundToInt().coerceIn(0, 255)

    /** Linear-light multiply: [stops] of exposure, [stops] may be negative. */
    fun exposureMultiplier(stops: Float): Float = 2f.pow(stops)
}
