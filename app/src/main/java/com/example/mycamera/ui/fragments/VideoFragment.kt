package com.example.mycamera.ui.fragments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mycamera.R
import com.example.mycamera.ui.components.CameraMode
import com.example.mycamera.ui.components.ModeSwitcher
import com.example.mycamera.ui.theme.MyCameraTheme

private enum class VideoUiState {
    READY,
    RECORDING,
    SAVING,
    ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoFragment(
    onPhotoClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    var mode by remember { mutableStateOf(CameraMode.VIDEO) }
    var uiState by remember { mutableStateOf(VideoUiState.READY) }
    var seconds by remember { mutableStateOf(0) }

    Scaffold(
        Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModeSwitcher(
                selected = mode,
                onSelect = { newMode ->
                    mode = newMode
                    if (newMode == CameraMode.PHOTO) onPhotoClick()
                },
                modifier = Modifier.padding(top = 60.dp)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "тут будет камера",
                    color = MaterialTheme.colorScheme.background,
                    style = MaterialTheme.typography.bodyLarge
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        .padding(vertical = 6.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState == VideoUiState.RECORDING) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = formatTime(seconds),
                        color = MaterialTheme.colorScheme.surface,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = when (uiState) {
                        VideoUiState.READY -> "готово к записи"
                        VideoUiState.RECORDING -> "идет запись"
                        VideoUiState.SAVING -> "сохранение"
                        VideoUiState.ERROR -> "ошибка"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onGalleryClick),
                    contentAlignment = Alignment.Center
                ) { }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(if (uiState == VideoUiState.RECORDING) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                        .clickable(enabled = uiState != VideoUiState.SAVING) {
                            when (uiState) {
                                VideoUiState.READY -> {
                                    uiState = VideoUiState.RECORDING
                                    seconds = 0
                                }
                                VideoUiState.RECORDING -> {
                                    uiState = VideoUiState.SAVING
                                }
                                VideoUiState.SAVING -> Unit
                                VideoUiState.ERROR -> uiState = VideoUiState.READY
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState == VideoUiState.RECORDING) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = uiState == VideoUiState.READY) { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.camera_side),
                        contentDescription = "switch camera",
                        tint = MaterialTheme.colorScheme.background
                    )
                }
            }
        }
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}



@Preview(
    showSystemUi = true,
    name = "video screen"
)
@Composable
private fun VideoScreenPreview() {
    MyCameraTheme {
        VideoFragment(
            onPhotoClick = {},
            onGalleryClick = {}
        )
    }
}