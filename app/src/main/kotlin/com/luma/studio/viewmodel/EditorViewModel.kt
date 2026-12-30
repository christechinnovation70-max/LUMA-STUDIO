package com.luma.studio.viewmodel

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewModelScope
import com.luma.studio.bitmap.BitmapCodec
import com.luma.studio.core.adjust.AdjustmentType
import com.luma.studio.core.adjust.AdjustmentPipeline
import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.edit.EditStack
import com.luma.studio.core.edit.EditState
import com.luma.studio.core.filter.FilterEngine
import com.luma.studio.core.filter.FilterPreset
import com.luma.studio.core.filter.FilterRepository
import com.luma.studio.core.geometry.CropRect
import com.luma.studio.core.geometry.Geometry
import com.luma.studio.core.geometry.Rotation
import com.luma.studio.core.image.ImageScaler
import com.luma.studio.core.image.PixelImage
import com.luma.studio.edit.RecipeRepository
import com.luma.studio.export.ImageExporter
import com.luma.studio.filter.CustomPresetRepository
import com.luma.studio.gallery.PhotoImporter
import com.luma.studio.model.EditorSheet
import com.luma.studio.model.ExportUiState
import com.luma.studio.model.FilterThumbnail
import com.luma.studio.model.PhotoEntry
import com.luma.studio.model.UiMessage
import com.luma.studio.util.DispatchersProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MVVM view model for the editor.
 *
 * Responsibilities:
 *  - own the undo/redo [EditStack] and expose it as [EditorUiState.editState];
 *  - keep a bounded preview decode of the source photo;
 *  - re-render only when the edit changes, cancelling any in-flight render;
 *  - run the pixel pipeline off the main thread and export full resolution.
 *
 * The view model never touches Android UI types beyond [ImageBitmap], which is
 * the one object that must cross into Compose.
 */
class EditorViewModel(
    private val importer: PhotoImporter,
    private val exporter: ImageExporter,
    private val recipes: RecipeRepository,
    private val customPresets: CustomPresetRepository,
    private val dispatchers: DispatchersProvider,
) : ViewModel() {

    /** Built-in looks followed by the user's saved custom presets. */
    private var presets: List<FilterPreset> = FilterRepository.ALL + customPresets.load()

    private val _ui = MutableStateFlow(EditorUiState())
    val ui: StateFlow<EditorUiState> = _ui.asStateFlow()

    private val stack = EditStack()

    /** Bounded preview pixels; the only image data held during editing. */
    private var previewSource: PixelImage? = null

    private var renderJob: Job? = null
    private var cropRenderJob: Job? = null
    private var messageId = 0L
    private var inAdjustmentStroke = false
    private var inGeometryStroke = false

    // ---------------------------------------------------------------- import

    fun import(uri: Uri) {
        if (_ui.value.isImporting) return
        _ui.update { it.copy(isImporting = true, message = null, exportState = ExportUiState.Idle) }
        viewModelScope.launch {
            importer.import(uri).fold(
                onSuccess = { entry -> load(entry) },
                onFailure = {
                    _ui.update {
                        it.copy(
                            isImporting = false,
                            message = UiMessage(nextMessageId(), IMPORT_ERROR),
                        )
                    }
                },
            )
        }
    }

    private suspend fun load(entry: PhotoEntry) {
        val bitmap = withContext(dispatchers.io) { BitmapCodec.decodePreview(entry.file) }
        if (bitmap == null) {
            importer.delete(entry)
            _ui.update {
                it.copy(isImporting = false, message = UiMessage(nextMessageId(), DECODE_ERROR))
            }
            return
        }

        val pixels = withContext(dispatchers.default) { BitmapCodec.toPixelImage(bitmap) }
        val original: ImageBitmap = withContext(dispatchers.default) { bitmap.asImageBitmap() }

        previewSource = pixels
        stack.clearHistory()

        // Non-destructive: restore the saved recipe for this photo, if any.
        val restored = withContext(dispatchers.io) { recipes.load(entry.id) } ?: EditState.DEFAULT
        if (!restored.isDefault) {
            stack.push(restored)
        }

        _ui.update {
            it.copy(
                photo = entry,
                original = original,
                preview = original,
                cropPreview = original,
                editState = stack.current,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                showOriginal = false,
                activeSheet = EditorSheet.ADJUST,
                isImporting = false,
                isRendering = false,
                exportState = ExportUiState.Idle,
            )
        }

        buildFilterThumbnails(pixels)
        if (!stack.current.isDefault) {
            scheduleRender(immediate = true)
        } else {
            scheduleCropRender(immediate = true)
        }
    }

    private fun buildFilterThumbnails(source: PixelImage) {
        viewModelScope.launch(dispatchers.default) {
            val small = ImageScaler.downscale(source, BitmapCodec.THUMBNAIL_MAX_EDGE)
            val thumbnails = presets.map { preset ->
                val rendered = AdjustmentPipeline.renderTone(
                    small,
                    Adjustments(filterId = preset.id),
                )
                FilterThumbnail(preset = preset, bitmap = BitmapCodec.toImageBitmap(rendered))
            }
            _ui.update { it.copy(filterThumbnails = thumbnails) }
        }
    }

    // ------------------------------------------------------------- rendering

    /**
     * Schedules a preview render. Any in-flight render is cancelled first, so a
     * fast slider drag costs one decode-and-render per pause rather than per
     * frame.
     */
    private fun scheduleRender(immediate: Boolean = false) {
        val source = previewSource ?: return
        renderJob?.cancel()
        val state = stack.current
        _ui.update { it.copy(isRendering = true) }

        renderJob = viewModelScope.launch {
            if (!immediate) delay(RENDER_DEBOUNCE_MS)
            val rendered: PixelImage = withContext(dispatchers.default) {
                AdjustmentPipeline.render(source, state)
            }
            val image = withContext(dispatchers.default) { BitmapCodec.toImageBitmap(rendered) }
            _ui.update { it.copy(preview = image, isRendering = false) }
        }
        scheduleCropRender(immediate = immediate)
    }

    /**
     * Renders the same edit with the crop cleared, so the crop handles always
     * sit over the exact uncropped image in which [CropRect] coordinates live.
     */
    private fun scheduleCropRender(immediate: Boolean = false) {
        val source = previewSource ?: return
        if (_ui.value.activeSheet != EditorSheet.CROP) return
        cropRenderJob?.cancel()
        val state = stack.current.copy(
            geometry = stack.current.geometry.copy(crop = CropRect.FULL),
        )
        cropRenderJob = viewModelScope.launch {
            if (!immediate) delay(RENDER_DEBOUNCE_MS)
            val rendered = withContext(dispatchers.default) {
                AdjustmentPipeline.render(source, state)
            }
            val image = withContext(dispatchers.default) { BitmapCodec.toImageBitmap(rendered) }
            _ui.update { it.copy(cropPreview = image) }
        }
    }

    private fun publishEditState() {
        _ui.update {
            it.copy(editState = stack.current, canUndo = stack.canUndo, canRedo = stack.canRedo)
        }
    }

    // ------------------------------------------------------------ adjustments

    fun beginAdjustmentStroke() {
        if (!inAdjustmentStroke) {
            stack.beginStroke()
            inAdjustmentStroke = true
        }
    }

    fun setAdjustment(type: AdjustmentType, value: Float) {
        beginAdjustmentStroke()
        stack.updateDuringStroke(stack.current.withAdjustment(type, value))
        publishEditState()
        scheduleRender()
    }

    fun endAdjustmentStroke() {
        if (!inAdjustmentStroke) return
        inAdjustmentStroke = false
        stack.endStroke()
        publishEditState()
    }

    fun selectFilter(filterId: String) {
        val isCustom = filterId.startsWith(CustomPresetRepository.CUSTOM_PREFIX)
        val next = if (isCustom) {
            // A custom preset is a complete tone recipe, so clear the tone
            // sliders to avoid applying it twice; keep sharpness.
            stack.current.copy(
                adjustments = stack.current.adjustments
                    .withFilter(filterId)
                    .copy(
                        exposure = 0f, brightness = 0f, contrast = 0f,
                        highlights = 0f, shadows = 0f, saturation = 0f,
                        warmth = 0f, tint = 0f,
                    ),
            )
        } else {
            stack.current.withFilter(filterId)
        }
        stack.push(next)
        publishEditState()
        scheduleRender()
    }

    /** Saves the current tone look as a reusable custom preset. */
    fun saveCustomPreset(name: String) {
        val current = stack.current.adjustments
        val effective = if (current.filterId.startsWith(CustomPresetRepository.CUSTOM_PREFIX)) {
            current.copy(
                filterId = Adjustments.DEFAULT_FILTER_ID,
                sharpness = 0f,
            )
        } else {
            FilterEngine.effectiveAdjustments(
                FilterRepository.byId(current.filterId),
                current.copy(sharpness = 0f, filterId = Adjustments.DEFAULT_FILTER_ID),
            ).copy(filterId = Adjustments.DEFAULT_FILTER_ID, sharpness = 0f)
        }
        val preset = customPresets.save(name, effective)
        presets = FilterRepository.ALL + customPresets.load()
        previewSource?.let { buildFilterThumbnails(it) }
        selectFilter(preset.id)
        _ui.update { it.copy(message = UiMessage(nextMessageId(), "Saved preset \"${preset.name}\"")) }
    }

    fun deleteCustomPreset(id: String) {
        if (!id.startsWith(CustomPresetRepository.CUSTOM_PREFIX)) return
        customPresets.delete(id)
        presets = FilterRepository.ALL + customPresets.load()
        if (stack.current.adjustments.filterId == id) {
            selectFilter(Adjustments.DEFAULT_FILTER_ID)
        }
        previewSource?.let { buildFilterThumbnails(it) }
    }

    // --------------------------------------------------------------- geometry

    fun beginGeometryStroke() {
        if (!inGeometryStroke) {
            stack.beginStroke()
            inGeometryStroke = true
        }
    }

    fun endGeometryStroke() {
        if (!inGeometryStroke) return
        inGeometryStroke = false
        stack.endStroke()
        publishEditState()
    }

    fun setStraighten(degrees: Float) {
        beginGeometryStroke()
        stack.updateDuringStroke(
            stack.current.copy(
                geometry = stack.current.geometry.copy(
                    straighten = Geometry.clampStraighten(degrees),
                ),
            ),
        )
        publishEditState()
        scheduleRender()
    }

    fun setCrop(rect: CropRect) {
        beginGeometryStroke()
        stack.updateDuringStroke(
            stack.current.copy(geometry = stack.current.geometry.withCrop(rect)),
        )
        publishEditState()
        scheduleRender()
    }

    fun applyAspectPreset(aspect: CropAspect) {
        if (aspect == CropAspect.FREE) return
        val source = previewSource ?: return
        val crop = if (aspect == CropAspect.ORIGINAL) {
            CropRect.FULL
        } else {
            val pixelAspect = source.width.toFloat() / source.height
            val target = aspect.ratio ?: return
            // CropRect is normalised, so convert the desired pixel ratio into
            // the equivalent normalised width / height ratio.
            centeredCrop(target / pixelAspect)
        }
        stack.push(stack.current.copy(geometry = stack.current.geometry.withCrop(crop)))
        publishEditState()
        scheduleRender()
    }

    /** Largest centred crop in normalised [0,1] space with the given ratio. */
    private fun centeredCrop(normalizedRatio: Float): CropRect {
        val full = CropRect.FULL
        return if (normalizedRatio < 1f) {
            val width = normalizedRatio
            val left = (1f - width) / 2f
            CropRect(left, 0f, left + width, 1f)
        } else {
            val height = 1f / normalizedRatio
            val top = (1f - height) / 2f
            CropRect(0f, top, 1f, top + height)
        }
    }

    fun rotateClockwise() = applyGeometry { it.copy(rotation = it.rotation then Rotation.RIGHT) }

    fun rotateCounterClockwise() = applyGeometry { it.copy(rotation = it.rotation then Rotation.LEFT) }

    fun flipHorizontal() = applyGeometry { it.copy(flipHorizontally = !it.flipHorizontally) }

    fun flipVertical() = applyGeometry { it.copy(flipVertically = !it.flipVertically) }

    private fun applyGeometry(transform: (Geometry) -> Geometry) {
        stack.push(stack.current.copy(geometry = transform(stack.current.geometry)))
        publishEditState()
        scheduleRender()
    }

    // ----------------------------------------------------------- undo / redo

    fun undo() {
        if (stack.undo() == null) return
        publishEditState()
        scheduleRender()
    }

    fun redo() {
        if (stack.redo() == null) return
        publishEditState()
        scheduleRender()
    }

    fun resetAll() {
        stack.reset(EditState.DEFAULT)
        publishEditState()
        scheduleRender()
    }

    // ------------------------------------------------------------------ sheets

    fun setSheet(sheet: EditorSheet) {
        _ui.update { it.copy(activeSheet = sheet) }
        if (sheet == EditorSheet.CROP) scheduleCropRender(immediate = true)
    }

    fun setShowOriginal(show: Boolean) {
        _ui.update { it.copy(showOriginal = show) }
    }

    // ------------------------------------------------------------------ export

    fun export() {
        val photo = _ui.value.photo ?: return
        if (_ui.value.isExporting) return

        _ui.update { it.copy(isExporting = true, exportState = ExportUiState.InProgress) }
        viewModelScope.launch {
            val state = bakeForOutput(_ui.value.editState)
            val result = exporter.export(photo.file, state)
            result.fold(
                onSuccess = { export ->
                    // Persist the recipe so the look can be reopened later.
                    withContext(dispatchers.io) { runCatching { recipes.save(photo.id, state) } }
                    _ui.update {
                        it.copy(
                            isExporting = false,
                            exportState = ExportUiState.Success(export),
                            message = UiMessage(nextMessageId(), EXPORT_SUCCESS),
                        )
                    }
                },
                onFailure = { error ->
                    _ui.update {
                        it.copy(
                            isExporting = false,
                            exportState = ExportUiState.Failure(error.message ?: EXPORT_ERROR),
                            message = UiMessage(nextMessageId(), EXPORT_ERROR),
                        )
                    }
                },
            )
        }
    }

    fun dismissMessage() {
        _ui.update { it.copy(message = null) }
    }

    fun dismissExportResult() {
        _ui.update { it.copy(exportState = ExportUiState.Idle) }
    }

    /** Leaves the editor and releases the preview bitmaps. */
    fun closeEditor() {
        renderJob?.cancel()
        cropRenderJob?.cancel()
        previewSource = null
        stack.clearHistory()
        inAdjustmentStroke = false
        inGeometryStroke = false
        _ui.update { EditorUiState() }
    }

    /**
     * Built-in filters are resolved by id inside :core. A custom preset lives in
     * app storage, so before exporting or persisting a recipe we fold its tone
     * into the adjustments; the rendered output and saved recipe are then
     * self-contained and identical to what the user saw on screen.
     */
    private fun bakeForOutput(state: EditState): EditState {
        val filterId = state.adjustments.filterId
        if (!filterId.startsWith(CustomPresetRepository.CUSTOM_PREFIX)) return state
        val preset = presets.firstOrNull { it.id == filterId } ?: return state
        val baked = FilterEngine.effectiveAdjustments(
            preset,
            state.adjustments.copy(filterId = Adjustments.DEFAULT_FILTER_ID),
        )
        return state.copy(adjustments = baked)
    }

    private fun nextMessageId(): Long = ++messageId

    companion object {
        private const val RENDER_DEBOUNCE_MS = 16L
        private const val IMPORT_ERROR = "That photo could not be imported."
        private const val DECODE_ERROR = "That file could not be read as an image."
        private const val EXPORT_SUCCESS = "Saved to Pictures/Luma Studio"
        private const val EXPORT_ERROR = "The photo could not be saved."
    }
}

/** Crop aspect presets. `ratio` is width / height; `null` means free. */
enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", null),
    SQUARE("Square", 1f),
    WIDE("Wide", 16f / 9f),
    TALL("Tall", 3f / 4f),
}
