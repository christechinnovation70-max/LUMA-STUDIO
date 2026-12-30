package com.luma.studio.core.adjust

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("ToneCurve LUT")
class ToneCurveTest {

    @Test
    @DisplayName("all-neutral parameters produce an identity LUT")
    fun identity() {
        val lut = ToneCurve.build(0f, 0f, 0f)
        assertEquals(ToneCurve.LUT_SIZE, lut.size)
        for (i in 0 until ToneCurve.LUT_SIZE) {
            assertEquals(i, lut[i], "LUT[$i] should be $i")
        }
    }

    @Test
    @DisplayName("exposure brightens midtones and never changes black")
    fun exposure() {
        val lut = ToneCurve.build(1f, 0f, 0f)
        assertEquals(0, lut[0])
        assertTrue(lut[128] > 150, "one stop of exposure should lift 128 to ~175, was ${lut[128]}")
        assertEquals(255, lut[255])

        val down = ToneCurve.build(-1f, 0f, 0f)
        assertTrue(down[128] < 110, "one stop down should darken 128, was ${down[128]}")
    }

    @Test
    @DisplayName("brightness adds a linear-light offset")
    fun brightness() {
        val lut = ToneCurve.build(0f, 1f, 0f)
        assertTrue(lut[0] > 0, "brightness should lift true black, was ${lut[0]}")
        assertTrue(lut[128] > 128, "mid grey should get brighter, was ${lut[128]}")

        val down = ToneCurve.build(0f, -1f, 0f)
        assertEquals(0, down[0])
        assertTrue(down[128] < 128, "negative brightness should darken mid grey, was ${down[128]}")
    }

    @Test
    @DisplayName("contrast increases the distance of tones from mid grey")
    fun contrast() {
        val flat = ToneCurve.build(0f, 0f, 0f)
        val high = ToneCurve.build(0f, 0f, 1f)

        val flatSpread = flat[220] - flat[40]
        val highSpread = high[220] - high[40]
        assertTrue(highSpread > flatSpread, "contrast should widen the ramp")
        assertEquals(255, high[255])
        assertEquals(0, high[0])
    }

    @Test
    @DisplayName("contrast is symmetric around 128")
    fun contrastSymmetry() {
        val lut = ToneCurve.build(0f, 0f, 0.5f)
        assertEquals(128, lut[128])
        val above = (lut[200] - 128).toFloat()
        val below = (128 - lut[56]).toFloat()
        assertEquals(above, below, 1f)
    }

    @Test
    @DisplayName("LUT is monotonic for every combination")
    fun monotonic() {
        val combos = listOf(
            Triple(1f, 1f, 1f),
            Triple(-1f, -1f, -1f),
            Triple(1f, -1f, 0.7f),
            Triple(-1f, 1f, 0.7f),
        )
        for ((exposure, brightness, contrast) in combos) {
            val lut = ToneCurve.build(exposure, brightness, contrast)
            for (i in 1 until lut.size) {
                assertTrue(lut[i] >= lut[i - 1], "LUT not monotonic at $i for $exposure/$brightness/$contrast")
            }
        }
    }
}
