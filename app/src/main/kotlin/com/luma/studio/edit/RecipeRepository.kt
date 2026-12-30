package com.luma.studio.edit

import android.content.Context
import com.luma.studio.core.edit.EditRecipeCodec
import com.luma.studio.core.edit.EditState
import java.io.File

/**
 * Persists the edit recipe for each photo as a small text file.
 *
 * This is what "non-destructive" means in practice: the recipe is saved next
 * to (never inside) the user's photo, so the exact look can be restored later
 * and re-rendered at any resolution.
 */
class RecipeRepository(private val context: Context) {

    private val directory: File
        get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    fun save(entryId: String, state: EditState): File {
        val file = fileFor(entryId)
        file.writeText(EditRecipeCodec.encode(state))
        return file
    }

    fun load(entryId: String): EditState? {
        val file = fileFor(entryId)
        if (!file.exists()) return null
        return EditRecipeCodec.decode(file.readText()).getOrNull()
    }

    fun delete(entryId: String) {
        fileFor(entryId).delete()
    }

    fun savedIds(): List<String> = directory.listFiles()
        ?.filter { it.extension == EXTENSION }
        ?.map { it.nameWithoutExtension }
        .orEmpty()

    private fun fileFor(entryId: String) = File(directory, "$entryId.$EXTENSION")

    companion object {
        private const val DIRECTORY = "recipes"
        private const val EXTENSION = "luma"
    }
}
