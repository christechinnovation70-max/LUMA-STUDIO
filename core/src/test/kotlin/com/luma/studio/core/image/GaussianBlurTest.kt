package com.luma.studio.core.image

import com.luma.studio.core.color.ColorMath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("GaussianBlur")
class GaussianBlurTest {

    @Test
    @DisplayName("kernels are normalised and symmetric")
    fun kernelShape() {
        val kernel = GaussianBlur.kernel(sigma = 1.2f, radius = 2)
        assertEquals(5, kernel.size)
        var sum = 0f
        for (v in kernel) sum += v
        assertEquals(1f, sum, 1e-5f)
        assertEquals(kernel[0], kernel[4], 1e-6f)
        assertEquals(kernel[1], kernel[3], 1e-6f)
    }

    @Test
    @DisplayName("radius zero returns a copy")
    fun zeroRadius() {
        val source = PixelImage.solid(5, 5, 0xFF102030.toInt())
        val out = GaussianBlur.blur(source, radius = 0)
        assertEquals(source, out)
        assertTrue(out !== source)
    }

    @Test
    @DisplayName("blurring a solid colour changes nothing")
    fun flatStaysFlat() {
        val source = PixelImage.solid(32, 32, ColorMath.argb(255, 70, 130, 210))
        val out = GaussianBlur.blur(source)
        assertEquals(0f, GaussianBlur.meanAbsoluteDifference(source, out), 1.5f)
    }

    @Test
    @DisplayName("blurring a step edge reduces the peak gradient")
    fun edgeSoftens() {
        val source = com.luma.studio.core.TestImages.stepEdge(32, 8)
        val out = GaussianBlur.blur(source)

        fun peakGradient(image: PixelImage): Int {
            var max = 0
            for (y in 0 until image.height) {
                for (x in 1 until image.width) {
                    val d = kotlin.math.abs(
                        ColorMath.red(image.pixels[y * image.width + x]) -
                            ColorMath.red(image.pixels[y * image.width + x - 1]),
                    )
                    if (d > max) max = d
                }
            }
            return max
        }

        assertTrue(peakGradient(out) < peakGradient(source))
    }

    @Test
    @DisplayName("mean absolute difference requires equal sizes")
    fun sizeGuard() {
        val a = PixelImage.solid(2, 2, 0xFFFFFFFF.toInt())
        val b = PixelImage.solid(3, 3, 0xFFFFFFFF.toInt())
        var thrown = false
        try {
            GaussianBlur.meanAbsoluteDifference(a, b)
        } catch (e: IllegalArgumentException) {
            thrown = true
        }
        assertTrue(thrown)
    }
}
