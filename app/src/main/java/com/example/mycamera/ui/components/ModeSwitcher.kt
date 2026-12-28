package com.example.mycamera.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.mycamera.data.MediaType


@Composable
fun ModeSwitcher(
    selected: MediaType,
    onSelect: (MediaType) -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false
) {
    if (horizontal) {
        Column(
            modifier = modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(48.dp)
        ) {
            ModeTab(
                text = "видео",
                active = selected == MediaType.VIDEO,
                onClick = { onSelect(MediaType.VIDEO) }
            )
            ModeTab(
                text = "фото",
                active = selected == MediaType.PHOTO,
                onClick = { onSelect(MediaType.PHOTO) }
            )
        }
    } else {
        Row(
            modifier = modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeTab(
                text = "фото",
                active = selected == MediaType.PHOTO,
                onClick = { onSelect(MediaType.PHOTO) }
            )
            ModeTab(
                text = "видео",
                active = selected == MediaType.VIDEO,
                onClick = { onSelect(MediaType.VIDEO) }
            )
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
    val textColor = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}