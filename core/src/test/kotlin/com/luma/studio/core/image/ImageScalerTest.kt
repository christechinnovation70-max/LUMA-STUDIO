package com.luma.studio.core.image

import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.image.ImageScaler
import com.luma.studio.core.image.PixelImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("ImageScaler")
class ImageScalerTest {

    @Test
    @DisplayName("downscale keeps the aspect ratio")
    fun aspectRatio() {
        val source = PixelImage.solid(100, 50, 0xFFFFFFFF.toInt())
        val out = ImageScaler.downscale(source, maxEdge = 50)
        assertEquals(50, out.width)
        assertEquals(25, out.height)
    }

    @Test
    @DisplayName("images already inside the limit are not enlarged")
    fun noUpscale() {
        val source = PixelImage.solid(20, 10, 0xFFFFFFFF.toInt())
        val out = ImageScaler.downscale(source, maxEdge = 50)
        assertEquals(20, out.width)
        assertEquals(10, out.height)
    }

    @Test
    @DisplayName("downscaling a solid colour keeps it solid")
    fun solidStaysSolid() {
        val source = PixelImage.solid(64, 48, ColorMath.argb(255, 10, 120, 240))
        val out = ImageScaler.downscale(source, maxEdge = 16)
        assertEquals(16, out.width)
        assertEquals(12, out.height)
        for (p in out.pixels) {
            assertEquals(10, ColorMath.red(p))
            assertEquals(120, ColorMath.green(p))
            assertEquals(240, ColorMath.blue(p))
        }
    }

    @Test
    @DisplayName("exact-size scaling reproduces the source")
    fun sameSizeIsCopy() {
        val source = PixelImage.solid(9, 7, 0xFF336699.toInt())
        val out = ImageScaler.scale(source, 9, 7)
        assertEquals(source, out)
    }

    @Test
    @DisplayName("upscaling preserves the mean colour")
    fun upscaleKeepsMean() {
        val source = PixelImage.solid(4, 4, ColorMath.argb(255, 100, 150, 200))
        val out = ImageScaler.scale(source, 16, 16)
        assertEquals(16, out.width)
        var sum = 0L
        for (p in out.pixels) sum += ColorMath.red(p)
        assertEquals(100f, sum.toFloat() / out.pixels.size, 1f)
        assertTrue(out.pixels.size == 256)
    }
}
