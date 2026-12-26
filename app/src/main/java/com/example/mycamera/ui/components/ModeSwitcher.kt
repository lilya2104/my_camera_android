package com.example.mycamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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


@Composable
fun ModeSwitcher(
    selected: CameraMode,
    onSelect: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeTab(
            text = "фото",
            active = selected == CameraMode.PHOTO,
            onClick = { onSelect(CameraMode.PHOTO) }
        )
        Spacer(Modifier.width(64.dp))
        ModeTab(
            text = "видео",
            active = selected == CameraMode.VIDEO,
            onClick = { onSelect(CameraMode.VIDEO) }
        )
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

enum class CameraMode { PHOTO, VIDEO }