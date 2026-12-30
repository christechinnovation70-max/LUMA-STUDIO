package com.luma.studio

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.luma.studio.bitmap.BitmapCodec
import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.edit.EditState
import com.luma.studio.core.geometry.Geometry
import com.luma.studio.core.geometry.Rotation
import com.luma.studio.edit.RecipeRepository
import com.luma.studio.filter.CustomPresetRepository
import com.luma.studio.gallery.PhotoImporter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Instrumented checks for the Android-specific storage and bitmap layer.
 * Run with `./gradlew connectedDebugAndroidTest` on a device or emulator.
 */
@RunWith(AndroidJUnit4::class)
class StorageInstrumentedTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun recipeRepositoryPreservesCompleteEditState() {
        val repo = RecipeRepository(context)
        val state = EditState(
            adjustments = Adjustments(
                exposure = 0.35f, contrast = -0.2f, warmth = 0.4f, sharpness = 0.5f,
                filterId = "vivid-warm",
            ),
            geometry = Geometry(rotation = Rotation.RIGHT, straighten = 3.5f),
        )
        try {
            repo.save("test-recipe", state)
            assertEquals(state, repo.load("test-recipe"))
        } finally {
            repo.delete("test-recipe")
        }
    }

    @Test
    fun customPresetRoundTrip() {
        val repo = CustomPresetRepository(context)
        val preset = repo.save("My Look", Adjustments(contrast = 0.25f, warmth = 0.3f))
        try {
            val loaded = repo.load().firstOrNull { it.id == preset.id }
            assertNotNull(loaded)
            assertEquals("My Look", loaded!!.name)
            assertEquals(0.25f, loaded.tone.contrast, 0.0001f)
            assertEquals(0.3f, loaded.tone.warmth, 0.0001f)
        } finally {
            repo.delete(preset.id)
        }
    }

    @Test
    fun importerCopiesOriginalWithoutModifyingIt() = runBlocking {
        val source = File(context.cacheDir, "luma-source.png")
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(10, 10, 0xFFFF8800.toInt())
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val originalBytes = source.readBytes()

        val importer = PhotoImporter(context)
        val entry = importer.import(Uri.fromFile(source)).getOrThrow()
        try {
            assertEquals(originalBytes.toList(), entry.file.readBytes().toList())
            val decoded = BitmapCodec.decodePreview(entry.file)
            assertNotNull(decoded)
            assertEquals(64, decoded!!.width)
            assertEquals(48, decoded.height)
        } finally {
            importer.delete(entry)
            source.delete()
        }
    }

    @Test
    fun bitmapConversionRoundTrip() {
        val pixels = com.luma.studio.core.image.PixelImage(
            width = 8,
            height = 8,
            pixels = IntArray(64) { 0xFF336699.toInt() },
        )
        val bitmap = BitmapCodec.toBitmap(pixels)
        val back = BitmapCodec.toPixelImage(bitmap)
        assertEquals(pixels, back)
        assertTrue(BitmapCodec.THUMBNAIL_MAX_EDGE > 0)
    }
}
