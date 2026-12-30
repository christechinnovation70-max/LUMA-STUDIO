package com.luma.studio.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.luma.studio.R
import com.luma.studio.model.FilterThumbnail
import com.luma.studio.ui.theme.LumaAccent

/** The Filters sheet: live thumbnails generated from the photo itself. */
@Composable
fun FilterPanel(
    thumbnails: List<FilterThumbnail>,
    selectedFilterId: String,
    onSelect: (String) -> Unit,
    onSavePreset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = stringResource(R.string.mode_filters), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            Text(
                text = "Save preset",
                style = MaterialTheme.typography.labelLarge,
                color = LumaAccent,
                modifier = Modifier
                    .clickable(onClick = onSavePreset)
                    .padding(8.dp),
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            items(thumbnails, key = { it.preset.id }) { item ->
                val selected = item.preset.id == selectedFilterId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSelect(item.preset.id) }
                        .padding(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (selected) Modifier.border(2.dp, LumaAccent, RoundedCornerShape(12.dp))
                                else Modifier,
                            ),
                    ) {
                        Image(
                            bitmap = item.bitmap,
                            contentDescription = stringResource(
                                R.string.cd_filter_thumbnail,
                                item.preset.name,
                            ),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.preset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) LumaAccent else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(84.dp),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
