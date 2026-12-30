package com.luma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.luma.studio.core.adjust.AdjustmentType
import com.luma.studio.core.edit.EditState
import com.luma.studio.ui.theme.LumaAccent
import com.luma.studio.ui.theme.LumaOnSurfaceVariant

private data class SliderSpec(val type: AdjustmentType, val iconRes: Int)

private val SLIDERS: List<SliderSpec> = listOf(
    SliderSpec(AdjustmentType.EXPOSURE, R.drawable.ic_exposure),
    SliderSpec(AdjustmentType.BRIGHTNESS, R.drawable.ic_brightness),
    SliderSpec(AdjustmentType.CONTRAST, R.drawable.ic_contrast),
    SliderSpec(AdjustmentType.HIGHLIGHTS, R.drawable.ic_highlights),
    SliderSpec(AdjustmentType.SHADOWS, R.drawable.ic_shadows),
    SliderSpec(AdjustmentType.SATURATION, R.drawable.ic_saturation),
    SliderSpec(AdjustmentType.WARMTH, R.drawable.ic_warmth),
    SliderSpec(AdjustmentType.TINT, R.drawable.ic_tint),
    SliderSpec(AdjustmentType.SHARPNESS, R.drawable.ic_sharpness),
)

/** The Adjust sheet: a horizontal carousel of nine live sliders. */
@Composable
fun AdjustPanel(
    editState: EditState,
    onStartStroke: () -> Unit,
    onValueChange: (AdjustmentType, Float) -> Unit,
    onEndStroke: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.mode_adjust),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.reset_adjustments),
                style = MaterialTheme.typography.labelLarge,
                color = LumaAccent,
                modifier = Modifier
                    .clickable {
                        onStartStroke()
                        AdjustmentType.entries.forEach { onValueChange(it, 0f) }
                        onEndStroke()
                    }
                    .padding(8.dp),
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(SLIDERS, key = { it.type.key }) { spec ->
                SliderCard(
                    spec = spec,
                    value = editState.adjustments[spec.type],
                    onStartStroke = onStartStroke,
                    onValueChange = onValueChange,
                    onEndStroke = onEndStroke,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SliderCard(
    spec: SliderSpec,
    value: Float,
    onStartStroke: () -> Unit,
    onValueChange: (AdjustmentType, Float) -> Unit,
    onEndStroke: () -> Unit,
) {
    val active = value != 0f
    Column(
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) LumaAccent.copy(alpha = 0.08f) else Color(0x14000000))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(spec.iconRes),
                contentDescription = null,
                tint = if (active) LumaAccent else LumaOnSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = spec.type.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) LumaAccent else Color.White,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatValue(value),
                style = MaterialTheme.typography.labelMedium,
                color = LumaOnSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        LumaSlider(
            value = value,
            onValueChange = { onValueChange(spec.type, it) },
            onValueChangeFinished = onEndStroke,
            onDragStarted = onStartStroke,
        )
    }
}

private fun formatValue(value: Float): String {
    val percent = (value * 100).toInt()
    return if (percent > 0) "+$percent" else percent.toString()
}
