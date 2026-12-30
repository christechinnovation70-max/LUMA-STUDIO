package com.luma.studio.bitmap

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import com.luma.studio.core.image.PixelImage
import java.io.File

/**
 * Converts between Android bitmaps and the engine's [PixelImage].
 *
 * Every decode goes through [decode], which bounds the decode size with
 * `inSampleSize`. That is the main memory guard in the app: the editing canvas
 * never sees more pixels than it can display, and full resolution is only
 * requested at export time.
 */
object BitmapCodec {

    /** Longest edge of the on-screen editing preview. */
    const val PREVIEW_MAX_EDGE = 1600

    /** Filter thumbnails are tiny; this is plenty for a carousel cell. */
    const val THUMBNAIL_MAX_EDGE = 72

    /**
     * Decodes [file] honouring EXIF rotation, downsampling so the longest edge
     * is at most [maxEdge] (use a huge value for full resolution).
     */
    fun decode(file: File, maxEdge: Int = PREVIEW_MAX_EDGE): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return applyExifRotation(file, decoded)
    }

    /** Decodes the bounded editing preview. */
    fun decodePreview(file: File): Bitmap? = decode(file, PREVIEW_MAX_EDGE)

    /** Decodes the full-resolution original, used only when exporting. */
    fun decodeFull(file: File): Bitmap? = decode(file, Int.MAX_VALUE)

    fun toPixelImage(bitmap: Bitmap): PixelImage {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return PixelImage(bitmap.width, bitmap.height, pixels)
    }

    fun toBitmap(image: PixelImage): Bitmap =
        Bitmap.createBitmap(image.pixels, image.width, image.height, Bitmap.Config.ARGB_8888)

    fun toImageBitmap(image: PixelImage): ImageBitmap = toBitmap(image).asImageBitmap()

    fun toImageBitmap(bitmap: Bitmap): ImageBitmap = bitmap.asImageBitmap()

    private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        if (maxEdge <= 0) return 1
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / 2 >= maxEdge) {
            longest /= 2
            sample *= 2
        }
        return sample
    }

    private fun applyExifRotation(file: File, bitmap: Bitmap): Bitmap {
        val degrees = try {
            when (
                ExifInterface(file.absolutePath)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (t: Throwable) {
            0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
