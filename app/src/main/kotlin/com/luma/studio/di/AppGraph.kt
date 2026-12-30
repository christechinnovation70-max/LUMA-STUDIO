package com.luma.studio.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.luma.studio.edit.RecipeRepository
import com.luma.studio.export.ImageExporter
import com.luma.studio.filter.CustomPresetRepository
import com.luma.studio.gallery.PhotoImporter
import com.luma.studio.util.AppDispatchers
import com.luma.studio.util.DispatchersProvider
import com.luma.studio.viewmodel.EditorViewModel

/**
 * Hand-rolled service locator.
 *
 * The dependency graph is three objects deep, so a DI framework would be
 * overhead; this keeps construction in one place and makes the ViewModel easy
 * to instantiate in tests.
 */
object AppGraph {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val dispatchers: DispatchersProvider get() = AppDispatchers

    fun photoImporter(): PhotoImporter = PhotoImporter(appContext)

    fun imageExporter(): ImageExporter = ImageExporter(appContext)

    fun recipeRepository(): RecipeRepository = RecipeRepository(appContext)

    fun customPresetRepository(): CustomPresetRepository = CustomPresetRepository(appContext)

    fun editorViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            EditorViewModel(
                importer = photoImporter(),
                exporter = imageExporter(),
                recipes = recipeRepository(),
                customPresets = customPresetRepository(),
                dispatchers = dispatchers,
            )
        }
    }
}
