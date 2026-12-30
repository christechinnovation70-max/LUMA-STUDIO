package com.luma.studio.core.image

/**
 * In-memory 8-bit ARGB_8888 image.
 *
 * This is the currency of the whole editor: the Android layer decodes a
 * [android.graphics.Bitmap] into a [PixelImage], the pure Kotlin engine renders
 * edits on it, and the export layer turns it back into a bitmap/JPEG. Keeping
 * the engine free of Android types is what makes it unit-testable on the host
 * JVM and safe to run on any background dispatcher.
 */
class PixelImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
) {

    init {
        require(width > 0 && height > 0) { "Dimensions must be positive, was ${width}x$height" }
        require(pixels.size == width * height) {
            "Pixel array size ${pixels.size} does not match ${width}x$height"
        }
    }

    /** Number of pixels, i.e. [width] * [height]. */
    val size: Int get() = pixels.size

    fun indexOf(x: Int, y: Int): Int = y * width + x

    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

    /** Structural copy so a render pass never mutates the caller's image. */
    fun copy(): PixelImage = PixelImage(width, height, pixels.copyOf())

    fun hasAlpha(): Boolean {
        for (p in pixels) {
            if ((p ushr 24) and 0xFF != 0xFF) return true
        }
        return false
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PixelImage) return false
        return width == other.width && height == other.height && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int = 31 * (31 * width + height) + pixels.contentHashCode()

    override fun toString(): String = "PixelImage(${width}x$height, ${pixels.size} px)"

    companion object {
        fun create(width: Int, height: Int): PixelImage =
            PixelImage(width, height, IntArray(width * height))

        fun solid(width: Int, height: Int, color: Int): PixelImage =
            PixelImage(width, height, IntArray(width * height) { color })
    }
}
