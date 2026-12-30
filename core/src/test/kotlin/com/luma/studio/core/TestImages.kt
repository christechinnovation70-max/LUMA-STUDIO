package com.luma.studio.core

import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.image.PixelImage

/**
 * Shared fixtures for the engine tests. Kept free of JUnit imports so it can
 * also be reused by the Android instrumentation tests later.
 */
object TestImages {

    fun grey(value: Int, width: Int = 4, height: Int = 4): PixelImage =
        PixelImage.solid(width, height, ColorMath.argb(255, value, value, value))

    fun color(width: Int = 4, height: Int = 4, r: Int, g: Int, b: Int): PixelImage =
        PixelImage.solid(width, height, ColorMath.argb(255, r, g, b))

    /** Horizontal black-to-white ramp, handy for curve and sharpness tests. */
    fun ramp(width: Int = 16, height: Int = 4): PixelImage {
        val image = PixelImage.create(width, height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = if (width == 1) 128 else x * 255 / (width - 1)
                image.pixels[y * width + x] = ColorMath.argb(255, v, v, v)
            }
        }
        return image
    }

    /** A gradual vertical edge, so unsharp-mask overshoot is not clamped away. */
    fun softEdge(width: Int = 24, height: Int = 8, transition: Int = 8): PixelImage {
        val image = PixelImage.create(width, height)
        val start = (width - transition) / 2
        val denominator = (transition - 1).coerceAtLeast(1)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = when {
                    x < start -> 0
                    x >= start + transition -> 255
                    else -> ((x - start) * 255f / denominator).toInt()
                }
                image.pixels[y * width + x] = ColorMath.argb(255, v, v, v)
            }
        }
        return image
    }

    /** A hard vertical step edge: black on the left, white on the right. */
    fun stepEdge(width: Int = 16, height: Int = 8): PixelImage {
        val image = PixelImage.create(width, height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = if (x < width / 2) 0 else 255
                image.pixels[y * width + x] = ColorMath.argb(255, v, v, v)
            }
        }
        return image
    }

    /** Distinct single-pixel colours in a 1x1 image. */
    fun pixel(r: Int, g: Int, b: Int): PixelImage = color(1, 1, r, g, b)

    fun meanRed(image: PixelImage): Float =
        image.pixels.sumOf { ColorMath.red(it).toLong() }.toFloat() / image.size

    fun meanGreen(image: PixelImage): Float =
        image.pixels.sumOf { ColorMath.green(it).toLong() }.toFloat() / image.size

    fun meanBlue(image: PixelImage): Float =
        image.pixels.sumOf { ColorMath.blue(it).toLong() }.toFloat() / image.size

    fun meanLuma(image: PixelImage): Float {
        var sum = 0f
        for (p in image.pixels) {
            sum += ColorMath.luminance(ColorMath.red(p), ColorMath.green(p), ColorMath.blue(p))
        }
        return sum / image.size
    }
}
