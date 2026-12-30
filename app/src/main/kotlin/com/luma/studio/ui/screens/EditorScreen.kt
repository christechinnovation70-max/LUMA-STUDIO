package com.luma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luma.studio.R
import com.luma.studio.model.EditorSheet
import com.luma.studio.ui.components.AdjustPanel
import com.luma.studio.ui.components.CompareButton
import com.luma.studio.ui.components.CropPanel
import com.luma.studio.ui.components.EditorTopBar
import com.luma.studio.ui.components.FilterPanel
import com.luma.studio.ui.components.ModeBar
import com.luma.studio.ui.components.OriginalBadge
import com.luma.studio.ui.components.PanelSurface
import com.luma.studio.ui.components.PhotoCanvas
import com.luma.studio.ui.theme.LumaBackground
import com.luma.studio.ui.theme.LumaOnSurfaceVariant
import com.luma.studio.ui.theme.LumaSurface
import com.luma.studio.viewmodel.EditorViewModel

/** Full-screen editor: top chrome, live photo canvas, and contextual bottom sheet. */
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    var showPresetDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    val cropEnabled = state.activeSheet == EditorSheet.CROP

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumaBackground),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onClose = viewModel::closeEditor,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onReset = viewModel::resetAll,
                onExport = viewModel::export,
            )

            // Canvas takes all remaining space above the bottom sheet.
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                PhotoCanvas(
                    original = state.original,
                    preview = if (cropEnabled) state.cropPreview ?: state.preview else state.preview,
                    showOriginal = state.showOriginal && !cropEnabled,
                    cropEnabled = cropEnabled,
                    crop = state.editState.geometry.crop,
                    onCropChange = viewModel::setCrop,
                    onCropChangeFinished = viewModel::endGeometryStroke,
                    modifier = Modifier.fillMaxSize(),
                )

                if (state.showOriginal && !cropEnabled) {
                    OriginalBadge(modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
                }

                if (state.isRendering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(LumaSurface, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.rendering),
                            style = MaterialTheme.typography.labelMedium,
                            color = LumaOnSurfaceVariant,
                        )
                    }
                }

                // Hold to compare with the untouched original.
                CompareButton(
                    showOriginal = state.showOriginal,
                    onPressChange = viewModel::setShowOriginal,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 12.dp),
                )

                // Swap photo without leaving the editor.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp)
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCC16161A))
                        .clickable(onClick = onPickPhoto),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_photo),
                        contentDescription = stringResource(R.string.cd_import),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            PanelSurface {
                when (state.activeSheet) {
                    EditorSheet.ADJUST -> AdjustPanel(
                        editState = state.editState,
                        onStartStroke = viewModel::beginAdjustmentStroke,
                        onValueChange = viewModel::setAdjustment,
                        onEndStroke = viewModel::endAdjustmentStroke,
                    )

                    EditorSheet.CROP -> CropPanel(
                        geometry = state.editState.geometry,
                        onStraightenStart = viewModel::beginGeometryStroke,
                        onStraighten = viewModel::setStraighten,
                        onStraightenEnd = viewModel::endGeometryStroke,
                        onRotateLeft = viewModel::rotateCounterClockwise,
                        onRotateRight = viewModel::rotateClockwise,
                        onFlipH = viewModel::flipHorizontal,
                        onFlipV = viewModel::flipVertical,
                        onAspect = viewModel::applyAspectPreset,
                    )

                    EditorSheet.FILTERS -> FilterPanel(
                        thumbnails = state.filterThumbnails,
                        selectedFilterId = state.editState.adjustments.filterId,
                        onSelect = viewModel::selectFilter,
                        onSavePreset = {
                            presetName = ""
                            showPresetDialog = true
                        },
                    )
                }
                ModeBar(active = state.activeSheet, onSelect = viewModel::setSheet)
            }
        }

        // Transient message / export result toast.
        state.message?.let { message ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xE6222228))
                    .clickable { viewModel.dismissMessage() }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
            }
        }

        if (state.isExporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x80000000))
                    .clickable(enabled = false) { },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(LumaSurface)
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.export_in_progress),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }

    if (showPresetDialog) {
        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = { Text("Save custom preset") },
            text = {
                Column {
                    Text(
                        text = "Stores the current look for reuse on any photo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LumaOnSurfaceVariant,
                    )
                    Spacer(Modifier.size(12.dp))
                    TextField(
                        value = presetName,
                        onValueChange = { presetName = it.take(24) },
                        singleLine = true,
                        placeholder = { Text("Preset name") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = LumaSurface,
                            unfocusedContainerColor = LumaSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFFFB300),
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveCustomPreset(presetName)
                    showPresetDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPresetDialog = false }) { Text("Cancel") }
            },
            containerColor = LumaSurface,
        )
    }
}
