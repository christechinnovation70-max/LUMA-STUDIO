package com.luma.studio.filter

import android.content.Context
import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.edit.EditRecipeCodec
import com.luma.studio.core.edit.EditState
import com.luma.studio.core.filter.FilterPreset
import java.io.File
import java.util.UUID

/**
 * Stores user-created presets as tiny text recipes in `filesDir/custom_presets`.
 *
 * A custom preset is just a [FilterPreset] with a tone recipe, so it uses the
 * exact same rendering path as the built-in looks. Nothing is written into the
 * user's photo library.
 */
class CustomPresetRepository(private val context: Context) {

    private val directory: File
        get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    fun load(): List<FilterPreset> = directory.listFiles()
        ?.filter { it.extension == EXTENSION }
        ?.mapNotNull { file -> decode(file) }
        ?.sortedBy { it.name }
        .orEmpty()

    fun save(name: String, tone: Adjustments): FilterPreset {
        val cleanName = name.trim().take(MAX_NAME_LENGTH).ifEmpty { DEFAULT_NAME }
        val id = "$CUSTOM_PREFIX${UUID.randomUUID().toString().take(8)}"
        val preset = FilterPreset(
            id = id,
            name = cleanName,
            tone = tone.copy(sharpness = 0f, filterId = Adjustments.DEFAULT_FILTER_ID),
        )
        val file = File(directory, "$id.$EXTENSION")
        file.writeText(buildString {
            appendLine(cleanName.replace('\n', ' '))
            append(EditRecipeCodec.encode(EditState(adjustments = preset.tone)))
        })
        return preset
    }

    fun delete(id: String) {
        File(directory, "$id.$EXTENSION").delete()
    }

    private fun decode(file: File): FilterPreset? = runCatching {
        val lines = file.readLines()
        val name = lines.firstOrNull()?.trim()?.ifEmpty { DEFAULT_NAME } ?: DEFAULT_NAME
        val recipe = lines.drop(1).joinToString("\n")
        val state = EditRecipeCodec.decode(recipe).getOrThrow()
        FilterPreset(
            id = file.nameWithoutExtension,
            name = name,
            tone = state.adjustments.copy(
                sharpness = 0f,
                filterId = Adjustments.DEFAULT_FILTER_ID,
            ),
        )
    }.getOrNull()

    companion object {
        const val CUSTOM_PREFIX = "custom-"
        private const val DIRECTORY = "custom_presets"
        private const val EXTENSION = "luma"
        private const val MAX_NAME_LENGTH = 24
        private const val DEFAULT_NAME = "Custom"
    }
}
