package com.luma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.luma.studio.R
import com.luma.studio.ui.theme.LumaAccent
import com.luma.studio.ui.theme.LumaBackground
import com.luma.studio.ui.theme.LumaOnBackground
import com.luma.studio.ui.theme.LumaOnSurfaceVariant

/** Premium welcome / empty state shown before a photo is chosen. */
@Composable
fun ImportScreen(
    onPickPhoto: () -> Unit,
    isImporting: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    Color(0xFF201A0C),
                    LumaBackground,
                    radius = 1100f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(LumaAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo),
                    contentDescription = null,
                    tint = LumaAccent,
                    modifier = Modifier.size(44.dp),
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.import_title),
                style = MaterialTheme.typography.titleLarge,
                color = LumaOnBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.import_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = LumaOnSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(40.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (isImporting) LumaAccent.copy(alpha = 0.6f) else LumaAccent)
                    .clickable(enabled = !isImporting, onClick = onPickPhoto)
                    .padding(horizontal = 32.dp, vertical = 16.dp),
            ) {
                Text(
                    text = if (isImporting) "Importing…" else stringResource(R.string.import_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF1A1400),
                )
            }

            Spacer(Modifier.height(36.dp))

            Text(
                text = "Your originals are never modified.\nEdits are saved non-destructively.",
                style = MaterialTheme.typography.labelMedium,
                color = LumaOnSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
