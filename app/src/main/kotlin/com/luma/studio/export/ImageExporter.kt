package com.luma.studio.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.luma.studio.bitmap.BitmapCodec
import com.luma.studio.core.adjust.AdjustmentPipeline
import com.luma.studio.core.edit.EditState
import com.luma.studio.model.ExportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders the full-resolution original and writes a high-quality JPEG into
 * `Pictures/Luma Studio`.
 *
 * The source file is opened read-only and never written to, so the user's
 * original is preserved byte for byte. On Android 10+ the write goes through
 * MediaStore with a relative path and no permission; older devices fall back to
 * the public Pictures directory, which needs WRITE_EXTERNAL_STORAGE.
 */
class ImageExporter(
    private val context: Context,
    private val quality: Int = DEFAULT_JPEG_QUALITY,
) {

    suspend fun export(source: File, state: EditState): Result<ExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val full = BitmapCodec.decodeFull(source)
                    ?: throw IOException("The original photo could not be decoded")

                val rendered = try {
                    val pixels = BitmapCodec.toPixelImage(full)
                    AdjustmentPipeline.render(pixels, state)
                } finally {
                    full.recycle()
                }

                val bitmap = BitmapCodec.toBitmap(rendered)
                val uri = writeJpeg(bitmap)
                ExportResult(uri = uri, width = bitmap.width, height = bitmap.height)
            }
        }

    private fun writeJpeg(bitmap: Bitmap): android.net.Uri {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "Luma_$timestamp.jpg"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeViaMediaStore(bitmap, displayName)
        } else {
            writeToPublicPictures(bitmap, displayName)
        }
    }

    private fun writeViaMediaStore(bitmap: Bitmap, displayName: String): android.net.Uri {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "$PICTURES_DIR/$LUMA_DIR")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create the output file")

        try {
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
                    throw IOException("JPEG encoding failed")
                }
            } ?: throw IOException("Could not open the output stream")
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }

        val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        return uri
    }

    /** Android 9 and below: write into public Pictures and notify the gallery. */
    private fun writeToPublicPictures(bitmap: Bitmap, displayName: String): android.net.Uri {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            LUMA_DIR,
        )
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Could not create $PICTURES_DIR/$LUMA_DIR")
        }
        val file = File(dir, displayName)
        file.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
                throw IOException("JPEG encoding failed")
            }
        }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
        return Uri.fromFile(file)
    }

    companion object {
        const val DEFAULT_JPEG_QUALITY = 95
        private const val PICTURES_DIR = "Pictures"
        private const val LUMA_DIR = "Luma Studio"
    }
}
