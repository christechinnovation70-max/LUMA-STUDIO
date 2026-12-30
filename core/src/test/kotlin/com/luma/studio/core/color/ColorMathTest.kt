package com.luma.studio.core.color

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("ColorMath")
class ColorMathTest {

    @Test
    @DisplayName("sRGB <-> linear round-trips within half an LSB")
    fun srgbRoundTrip() {
        for (i in 0..255) {
            val v = i / 255f
            val restored = ColorMath.linearToSrgb(ColorMath.srgbToLinear(v))
            assertEquals(v, restored, 0.002f, "round-trip failed at $i")
        }
    }

    @Test
    @DisplayName("black and white are fixed points of the transfer functions")
    fun endpoints() {
        assertEquals(0f, ColorMath.srgbToLinear(0f), 1e-6f)
        assertEquals(1f, ColorMath.srgbToLinear(1f), 1e-6f)
        assertEquals(0f, ColorMath.linearToSrgb(0f), 1e-6f)
        assertEquals(1f, ColorMath.linearToSrgb(1f), 1e-6f)
    }

    @Test
    @DisplayName("channel packing is lossless")
    fun channelPacking() {
        val argb = ColorMath.argb(12, 34, 56, 78)
        assertEquals(12, ColorMath.alpha(argb))
        assertEquals(34, ColorMath.red(argb))
        assertEquals(56, ColorMath.green(argb))
        assertEquals(78, ColorMath.blue(argb))
    }

    @DisplayName("channels outside 0..255 are clamped")
    @Test
    fun channelClamping() {
        val argb = ColorMath.argb(300, -5, 128, 999)
        assertEquals(255, ColorMath.alpha(argb))
        assertEquals(0, ColorMath.red(argb))
        assertEquals(128, ColorMath.green(argb))
        assertEquals(255, ColorMath.blue(argb))
    }

    @Test
    @DisplayName("Rec.709 luminance is weight-ordered green > red > blue")
    fun luminanceWeights() {
        val red = ColorMath.luminance(255, 0, 0)
        val green = ColorMath.luminance(0, 255, 0)
        val blue = ColorMath.luminance(0, 0, 255)
        assertTrue(green > red, "green should be brighter than red")
        assertTrue(red > blue, "red should be brighter than blue")
        assertEquals(255f, ColorMath.luminance(255, 255, 255), 0.01f)
    }

    @Test
    @DisplayName("exposure multiplier follows stops")
    fun exposureMultiplier() {
        assertEquals(1f, ColorMath.exposureMultiplier(0f), 1e-6f)
        assertEquals(2f, ColorMath.exposureMultiplier(1f), 1e-6f)
        assertEquals(0.5f, ColorMath.exposureMultiplier(-1f), 1e-6f)
    }

    @Test
    @DisplayName("smoothstep stays inside the unit interval")
    fun smoothstepBounds() {
        assertEquals(0f, ColorMath.smoothstep(0f, 1f, -5f), 1e-6f)
        assertEquals(1f, ColorMath.smoothstep(0f, 1f, 5f), 1e-6f)
        assertEquals(0.5f, ColorMath.smoothstep(0f, 1f, 0.5f), 1e-6f)
    }
}
