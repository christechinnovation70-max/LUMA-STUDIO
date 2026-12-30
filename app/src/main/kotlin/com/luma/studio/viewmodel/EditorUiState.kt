package com.luma.studio.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import com.luma.studio.core.edit.EditState
import com.luma.studio.model.EditorSheet
import com.luma.studio.model.ExportUiState
import com.luma.studio.model.FilterThumbnail
import com.luma.studio.model.PhotoEntry
import com.luma.studio.model.UiMessage

/**
 * Everything the editor screen renders.
 *
 * [original] is the untouched preview; [preview] is the same pixels after the
 * current [editState]. Keeping both is what makes press-and-hold comparison
 * instant, with no second render.
 */
data class EditorUiState(
    val photo: PhotoEntry? = null,
    val original: ImageBitmap? = null,
    val preview: ImageBitmap? = null,
    /** Same edits as [preview] but without the crop, used as the crop overlay base. */
    val cropPreview: ImageBitmap? = null,
    val editState: EditState = EditState.DEFAULT,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showOriginal: Boolean = false,
    val activeSheet: EditorSheet = EditorSheet.ADJUST,
    val filterThumbnails: List<FilterThumbnail> = emptyList(),
    val isRendering: Boolean = false,
    val isImporting: Boolean = false,
    val isExporting: Boolean = false,
    val exportState: ExportUiState = ExportUiState.Idle,
    val message: UiMessage? = null,
) {
    val hasPhoto: Boolean get() = photo != null
}
