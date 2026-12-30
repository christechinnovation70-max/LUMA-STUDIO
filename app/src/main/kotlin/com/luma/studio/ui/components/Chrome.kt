package com.luma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luma.studio.R
import com.luma.studio.model.EditorSheet
import com.luma.studio.ui.theme.LumaAccent
import com.luma.studio.ui.theme.LumaBackground
import com.luma.studio.ui.theme.LumaOnBackground
import com.luma.studio.ui.theme.LumaOnSurfaceVariant
import com.luma.studio.ui.theme.LumaSurface

/**
 * A square, borderless icon button with a generous 44 dp touch target, matching
 * the iOS Photos tool bar.
 */
@Composable
fun LumaIconButton(
    iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LumaOnBackground,
    size: Dp = 44.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.28f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/** The top tool bar: close, undo/redo/reset, export. */
@Composable
fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(LumaBackground)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumaIconButton(
            iconRes = R.drawable.ic_close,
            contentDescription = "Close editor",
            onClick = onClose,
        )

        Spacer(Modifier.size(4.dp))

        LumaIconButton(
            iconRes = R.drawable.ic_undo,
            contentDescription = "Undo",
            onClick = onUndo,
            enabled = canUndo,
        )
        LumaIconButton(
            iconRes = R.drawable.ic_redo,
            contentDescription = "Redo",
            onClick = onRedo,
            enabled = canRedo,
        )
        LumaIconButton(
            iconRes = R.drawable.ic_reset,
            contentDescription = "Reset all adjustments",
            onClick = onReset,
        )

        Spacer(Modifier.weight(1f))

        // "Done" pill, the primary action.
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(LumaAccent)
                .clickable(onClick = onExport)
                .padding(horizontal = 18.dp, vertical = 9.dp),
        ) {
            Text(
                text = "Done",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF1A1400),
            )
        }
    }
}

/** Bottom segmented control that switches between Adjust / Crop / Filters. */
@Composable
fun ModeBar(
    active: EditorSheet,
    onSelect: (EditorSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeItem(
            iconRes = R.drawable.ic_adjust,
            label = "Adjust",
            selected = active == EditorSheet.ADJUST,
            onClick = { onSelect(EditorSheet.ADJUST) },
        )
        ModeItem(
            iconRes = R.drawable.ic_crop,
            label = "Crop",
            selected = active == EditorSheet.CROP,
            onClick = { onSelect(EditorSheet.CROP) },
        )
        ModeItem(
            iconRes = R.drawable.ic_filters,
            label = "Filters",
            selected = active == EditorSheet.FILTERS,
            onClick = { onSelect(EditorSheet.FILTERS) },
        )
    }
}

@Composable
private fun ModeItem(
    iconRes: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) LumaAccent else LumaOnSurfaceVariant
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}

/**
 * Press-and-hold button that reveals the untouched photo.
 * The comparison is instant because both bitmaps are already in memory.
 */
@Composable
fun CompareButton(
    showOriginal: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    // A press, not a click, drives the comparison.
    LaunchedEffect(pressed) { onPressChange(pressed) }

    val active = pressed || showOriginal
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) LumaAccent else Color(0xCC16161A))
            .clickable(interactionSource = interaction, indication = null) { }
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = "Original",
            style = MaterialTheme.typography.labelLarge,
            color = if (active) Color(0xFF1A1400) else LumaOnSurfaceVariant,
        )
    }
}

/** Small badge shown over the canvas while the original is visible. */
@Composable
fun OriginalBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC000000))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = "Original",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

/** Thin surface used behind the bottom panels. */
@Composable
fun PanelSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(LumaSurface),
    ) {
        content()
    }
}
