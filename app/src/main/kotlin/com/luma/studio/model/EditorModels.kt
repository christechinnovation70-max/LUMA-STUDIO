package com.luma.studio.model

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import com.luma.studio.core.filter.FilterPreset
import java.io.File

/** Which bottom sheet is open. */
enum class EditorSheet {
    ADJUST,
    CROP,
    FILTERS,
}

/**
 * A photo the user picked. The original gallery item is never touched: the
 * bytes are copied into app-private storage once, and every later read
 * (preview, export) comes from that copy.
 */
data class PhotoEntry(
    val id: String,
    val file: File,
)

/** A rendered filter thumbnail for the carousel. */
data class FilterThumbnail(
    val preset: FilterPreset,
    val bitmap: ImageBitmap,
)

/** Result of a successful export. */
data class ExportResult(
    val uri: Uri,
    val width: Int,
    val height: Int,
)

/** Export progress surfaced to the UI. */
sealed interface ExportUiState {
    data object Idle : ExportUiState
    data object InProgress : ExportUiState
    data class Success(val result: ExportResult) : ExportUiState
    data class Failure(val message: String) : ExportUiState
}

/** A transient message shown in a snackbar. */
data class UiMessage(
    val id: Long,
    val text: String,
)
