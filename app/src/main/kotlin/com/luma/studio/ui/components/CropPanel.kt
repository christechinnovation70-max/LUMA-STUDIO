package com.luma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luma.studio.R
import com.luma.studio.core.geometry.CropRect
import com.luma.studio.core.geometry.Geometry
import com.luma.studio.ui.theme.LumaAccent
import com.luma.studio.ui.theme.LumaOnSurfaceVariant
import com.luma.studio.ui.theme.LumaSurfaceRaised
import com.luma.studio.viewmodel.CropAspect
import com.luma.studio.viewmodel.EditorViewModel

/** Crop/rotate/straighten sheet, paired with the interactive [PhotoCanvas] overlay. */
@Composable
fun CropPanel(
    geometry: Geometry,
    onStraightenStart: () -> Unit,
    onStraighten: (Float) -> Unit,
    onStraightenEnd: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onAspect: (CropAspect) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.mode_crop), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.reset_adjustments),
                style = MaterialTheme.typography.labelLarge,
                color = LumaAccent,
                modifier = Modifier
                    .clickable { onAspect(CropAspect.ORIGINAL) }
                    .padding(8.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CropAction(R.drawable.ic_rotate_left, R.string.crop_rotate_left, "L", onRotateLeft)
            CropAction(R.drawable.ic_rotate_right, R.string.crop_rotate_right, "R", onRotateRight)
            CropAction(R.drawable.ic_flip_h, R.string.crop_flip_horizontal, "↔", onFlipH)
            CropAction(R.drawable.ic_flip_v, R.string.crop_flip_vertical, "↕", onFlipV)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_straighten),
                contentDescription = null,
                tint = LumaOnSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.crop_straighten), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.size(10.dp))
            Text(
                text = "%+.1f°".format(geometry.straighten),
                style = MaterialTheme.typography.labelMedium,
                color = if (geometry.straighten != 0f) LumaAccent else LumaOnSurfaceVariant,
            )
        }
        LumaSlider(
            value = geometry.straighten / Geometry.MAX_STRAIGHTEN,
            valueRange = -1f..1f,
            onValueChange = { onStraighten(it * Geometry.MAX_STRAIGHTEN) },
            onDragStarted = onStraightenStart,
            onValueChangeFinished = onStraightenEnd,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(Modifier.height(4.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CropAspect.entries) { aspect ->
                val selected = when (aspect) {
                    CropAspect.ORIGINAL -> geometry.crop == CropRect.FULL
                    CropAspect.FREE -> false
                    else -> false
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) LumaAccent else LumaSurfaceRaised)
                        .clickable { onAspect(aspect) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = aspect.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color(0xFF1A1400) else Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CropAction(iconRes: Int, labelRes: Int, badge: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(LumaSurfaceRaised)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = stringResource(labelRes),
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(2.dp))
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium,
            color = LumaOnSurfaceVariant,
        )
    }
}
