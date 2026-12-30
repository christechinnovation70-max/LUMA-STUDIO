package com.luma.studio.core.geometry

import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.image.PixelImage
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Applies a [Geometry] to a [PixelImage].
 *
 * Order matters and is fixed: crop, then straighten, then rotate, then flip.
 * Each step returns a brand-new image and never mutates the input, so a render
 * pass can be retried (slider drags, undo) without corrupting the source.
 */
object Transform {

    fun apply(source: PixelImage, geometry: Geometry): PixelImage {
        if (geometry.isIdentity) return source.copy()
        var image = crop(source, geometry.crop)
        if (geometry.straighten != 0f) image = straighten(image, geometry.straighten)
        if (geometry.rotation != Rotation.NONE) image = rotate(image, geometry.rotation)
        if (geometry.flipHorizontally || geometry.flipVertically) {
            image = flip(image, geometry.flipHorizontally, geometry.flipVertically)
        }
        return image
    }

    /**
     * Crops to a normalised rectangle. The rect is converted to integer pixel
     * bounds with rounding, so the result is stable across repeated renders.
     */
    fun crop(image: PixelImage, crop: CropRect): PixelImage {
        val rect = crop.normalized().coerced()
        if (rect == CropRect.FULL) return image.copy()

        val x0 = (rect.left * image.width).roundToInt().coerceIn(0, image.width - 1)
        val y0 = (rect.top * image.height).roundToInt().coerceIn(0, image.height - 1)
        val x1 = (rect.right * image.width).roundToInt().coerceIn(x0 + 1, image.width)
        val y1 = (rect.bottom * image.height).roundToInt().coerceIn(y0 + 1, image.height)

        val outWidth = x1 - x0
        val outHeight = y1 - y0
        val out = PixelImage.create(outWidth, outHeight)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until outHeight) {
            val srcRow = (y + y0) * image.width + x0
            System.arraycopy(src, srcRow, dst, y * outWidth, outWidth)
        }
        return out
    }

    /**
     * Lossless rotation by a multiple of 90 degrees.
     */
    fun rotate(image: PixelImage, rotation: Rotation): PixelImage = when (rotation) {
        Rotation.NONE -> image.copy()
        Rotation.UPSIDE_DOWN -> rotateTwice(image)
        Rotation.RIGHT -> rotate90Clockwise(image)
        Rotation.LEFT -> rotateThrice(image)
    }

    private fun rotate90Clockwise(image: PixelImage): PixelImage {
        val w = image.width
        val h = image.height
        val out = PixelImage.create(h, w)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                // old (x, y) -> new (h - 1 - y, x)
                dst[x * h + (h - 1 - y)] = src[row + x]
            }
        }
        return out
    }

    private fun rotateTwice(image: PixelImage): PixelImage {
        val w = image.width
        val h = image.height
        val out = PixelImage.create(w, h)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                dst[(h - 1 - y) * w + (w - 1 - x)] = src[row + x]
            }
        }
        return out
    }

    private fun rotateThrice(image: PixelImage): PixelImage {
        // Three clockwise rotations == one counter-clockwise rotation.
        val once = rotate90Clockwise(image)
        return rotate90Clockwise(rotate90Clockwise(once))
    }

    /**
     * Rotates the content by [degrees] (clockwise on screen) and expands the
     * canvas so nothing is clipped, matching the behaviour of iOS Photos.
     * Sampling is bilinear; pixels outside the source become transparent.
     */
    fun straighten(image: PixelImage, degrees: Float): PixelImage {
        if (degrees == 0f) return image.copy()
        val angle = Math.toRadians(degrees.toDouble())
        val cos = cos(angle).toFloat()
        val sin = sin(angle).toFloat()

        val w = image.width
        val h = image.height
        val outWidth = (abs(w * cos) + abs(h * sin)).roundToInt().coerceAtLeast(1)
        val outHeight = (abs(w * sin) + abs(h * cos)).roundToInt().coerceAtLeast(1)

        val out = PixelImage.create(outWidth, outHeight)
        val src = image.pixels
        val dst = out.pixels
        val cx = w / 2f
        val cy = h / 2f
        val ncx = outWidth / 2f
        val ncy = outHeight / 2f

        for (y in 0 until outHeight) {
            val dy = y - ncy
            for (x in 0 until outWidth) {
                val dx = x - ncx
                // Inverse rotation (rotate back by -angle).
                val srcX = cx + dx * cos + dy * sin
                val srcY = cy - dx * sin + dy * cos
                dst[y * outWidth + x] = sampleBilinear(src, w, h, srcX, srcY)
            }
        }
        return out
    }

    /** Horizontal and/or vertical mirror. */
    fun flip(image: PixelImage, horizontal: Boolean, vertical: Boolean): PixelImage {
        if (!horizontal && !vertical) return image.copy()
        val w = image.width
        val h = image.height
        val out = PixelImage.create(w, h)
        val src = image.pixels
        val dst = out.pixels
        for (y in 0 until h) {
            val srcRow = y * w
            val dstRow = (if (vertical) h - 1 - y else y) * w
            for (x in 0 until w) {
                dst[dstRow + (if (horizontal) w - 1 - x else x)] = src[srcRow + x]
            }
        }
        return out
    }

    /**
     * Bilinear sample with transparent fallback outside the image bounds.
     * Edge clamping is intentionally avoided here: a rotated image should show
     * transparent corners, not smeared edge colours.
     */
    private fun sampleBilinear(
        pixels: IntArray,
        width: Int,
        height: Int,
        x: Float,
        y: Float,
    ): Int {
        if (x < 0f || y < 0f || x > width - 1f || y > height - 1f) return 0

        val x0 = x.toInt().coerceIn(0, width - 1)
        val y0 = y.toInt().coerceIn(0, height - 1)
        val x1 = (x0 + 1).coerceIn(0, width - 1)
        val y1 = (y0 + 1).coerceIn(0, height - 1)
        val fx = (x - x0).coerceIn(0f, 1f)
        val fy = (y - y0).coerceIn(0f, 1f)

        val p00 = pixels[y0 * width + x0]
        val p10 = pixels[y0 * width + x1]
        val p01 = pixels[y1 * width + x0]
        val p11 = pixels[y1 * width + x1]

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

        return ColorMath.argb(
            ColorMath.clamp255(a),
            ColorMath.clamp255(r),
            ColorMath.clamp255(g),
            ColorMath.clamp255(b),
        )
    }
}
