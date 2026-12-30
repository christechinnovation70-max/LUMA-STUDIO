package com.luma.studio.gallery

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.luma.studio.model.PhotoEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Copies a picked image into app-private storage.
 *
 * The Android Photo Picker hands out a temporary URI grant, so the editor makes
 * its own durable copy up front. That has three benefits: the gallery original
 * is never modified, the copy survives process death, and export never needs a
 * storage permission.
 */
class PhotoImporter(private val context: Context) {

    suspend fun import(uri: Uri): Result<PhotoEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            val extension = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                mimeType.contains("gif") -> "gif"
                else -> "jpg"
            }

            val originals = File(context.filesDir, ORIGINALS_DIR).apply { mkdirs() }
            val file = File(originals, "${UUID.randomUUID()}.$extension")

            resolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IOException("Unable to open the selected image")

            // Validate that the copy really is a decodable image and drop it if not.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                file.delete()
                throw IOException("The selected file is not a readable image")
            }

            PhotoEntry(id = file.nameWithoutExtension, file = file)
        }
    }

    /** Removes the private copy, e.g. when the user discards a photo. */
    fun delete(entry: PhotoEntry) {
        entry.file.delete()
    }

    companion object {
        private const val ORIGINALS_DIR = "originals"
    }
}
