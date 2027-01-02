package com.example.mycamera.ui.fragments

import android.Manifest
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.mycamera.R
import com.example.mycamera.camera.CameraController
import com.example.mycamera.data.MediaRepository
import com.example.mycamera.data.MediaRepositoryImpl
import com.example.mycamera.data.MediaType
import com.example.mycamera.ui.components.ModeSwitcher
import com.example.mycamera.ui.components.rememberPermissionState
import com.example.mycamera.ui.theme.MyCameraTheme
import kotlinx.coroutines.delay

enum class VideoUiState {
    PREPARING, READY, RECORDING, SAVING, ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoFragment(
    onPhotoClick: () -> Unit,
    onGalleryClick: () -> Unit,
    initialState: VideoUiState = VideoUiState.PREPARING
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository: MediaRepository = remember { MediaRepositoryImpl(context) }
    val cameraController = remember { CameraController(context, lifecycleOwner, repository) }
    val cameraReady by cameraController.cameraReady.collectAsStateWithLifecycle()

    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val audioPermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    var mode by remember { mutableStateOf(MediaType.VIDEO) }
    var uiState by remember { mutableStateOf(initialState) }
    var seconds by remember { mutableStateOf(0) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var cameraInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(cameraReady) {
        if (cameraReady) {
            cameraInitialized = true
            uiState = VideoUiState.READY
        } else if (!cameraInitialized) {
            uiState = VideoUiState.PREPARING
        }
    }
    LaunchedEffect(uiState) {
        if (uiState == VideoUiState.RECORDING) {
            seconds = 0
            while (true) {
                delay(1000)
                seconds++
            }
        } else { seconds = 0 }
    }
    LaunchedEffect(Unit) {
        if (!cameraPermission.granted) {
            cameraPermission.request()
        }
        if (!audioPermission.granted) {
            audioPermission.request()
        }
    }
    DisposableEffect(Unit) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (cameraController.isRecording.value) {
                    uiState = VideoUiState.SAVING
                    cameraController.stopRecording()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cameraController.stopRecordingAndRelease()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeSwitcher(
                    selected = mode,
                    onSelect = { newMode ->
                        mode = newMode
                        if (newMode == MediaType.PHOTO) onPhotoClick()
                    },
                    horizontal = true
                )
                Spacer(Modifier.width(24.dp))
                VideoPreviewBox(
                    onPreviewViewReady = { view ->
                        previewView = view
                        cameraController.start(view)
                    },
                    uiState = uiState,
                    seconds = seconds,
                    hasCameraPermission = cameraPermission.granted,
                    hasAudioPermission = audioPermission.granted,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(4f / 3f)
                        .padding(16.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier
                        .width(140.dp)
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VideoControls(
                        uiState = uiState,
                        onGalleryClick = onGalleryClick,
                        onToggleRecord = {
                            when (uiState) {
                                VideoUiState.READY -> {
                                    val started = cameraController.startRecording(
                                        withAudio = audioPermission.granted
                                    ) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> {
                                                uiState = VideoUiState.RECORDING
                                                seconds = 0
                                            }
                                            is VideoRecordEvent.Finalize -> {
                                                uiState = if (event.error == VideoRecordEvent.Finalize.ERROR_NONE)
                                                    VideoUiState.READY else VideoUiState.ERROR
                                            }
                                            else -> Unit
                                        }
                                    }
                                    if (!started) {
                                        uiState = VideoUiState.ERROR
                                    }
                                }
                                VideoUiState.RECORDING -> {
                                    uiState = VideoUiState.SAVING
                                    cameraController.stopRecording()
                                }
                                else -> Unit
                            }
                        },
                        onSwitchCamera = {
                            if (uiState == VideoUiState.RECORDING) {
                                cameraController.switchCameraInVideo()
                            } else {
                                previewView?.let { view ->
                                    cameraController.switchCamera(view)
                                }
                            }
                        }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ModeSwitcher(
                    selected = mode,
                    onSelect = { newMode ->
                        mode = newMode
                        if (newMode == MediaType.PHOTO) onPhotoClick()
                    },
                    modifier = Modifier.statusBarsPadding()
                )
                Spacer(Modifier.height(32.dp))
                VideoPreviewBox(
                    onPreviewViewReady = { view ->
                        previewView = view
                        cameraController.start(view)
                    },
                    uiState = uiState,
                    seconds = seconds,
                    hasCameraPermission = cameraPermission.granted,
                    hasAudioPermission = audioPermission.granted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 32.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VideoControls(
                        uiState = uiState,
                        onGalleryClick = onGalleryClick,
                        onToggleRecord = {
                            when (uiState) {
                                VideoUiState.READY -> {
                                    val started = cameraController.startRecording(
                                        withAudio = audioPermission.granted
                                    ) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> {
                                                uiState = VideoUiState.RECORDING
                                                seconds = 0
                                            }
                                            is VideoRecordEvent.Finalize -> {
                                                uiState = if (event.error == VideoRecordEvent.Finalize.ERROR_NONE)
                                                    VideoUiState.READY else VideoUiState.ERROR
                                            }
                                            else -> Unit
                                        }
                                    }
                                    if (!started) {
                                        uiState = VideoUiState.ERROR
                                    }
                                }
                                VideoUiState.RECORDING -> {
                                    uiState = VideoUiState.SAVING
                                    cameraController.stopRecording()
                                }
                                else -> Unit
                            }
                        },
                        onSwitchCamera = {
                            if (uiState == VideoUiState.RECORDING) {
                                cameraController.switchCameraInVideo()
                            } else {
                                previewView?.let { view ->
                                    cameraController.switchCamera(view)
                                }
                            }
                        },
                        horizontal = true
                    )
                }
            }
        }

        if (uiState == VideoUiState.ERROR || uiState == VideoUiState.SAVING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.8f))
                    .clickable(enabled = true, onClick = {})
                    .padding(horizontal = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState == VideoUiState.SAVING) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            text = "сохранение...",
                            color = MaterialTheme.colorScheme.background,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        Text(
                            text = "ошибка записи",
                            color = MaterialTheme.colorScheme.background,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "произошла ошибка при записи видео, попробуйте повторить",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { uiState = VideoUiState.READY },
                            colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.secondary)
                        ) {
                            Text(
                                text = "повторить",
                                color = MaterialTheme.colorScheme.surface,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPreviewBox(
    onPreviewViewReady: (PreviewView) -> Unit,
    uiState: VideoUiState,
    seconds: Int,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.secondary),
        contentAlignment = Alignment.Center
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also { view ->
                        onPreviewViewReady(view)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "нет доступа к камере",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "разрешить доступ можно в настройках",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (uiState == VideoUiState.PREPARING && hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.secondary)
                    .clickable(enabled = true, onClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "подождите",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "идет подготовка камеры...",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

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

        if (!hasAudioPermission) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.nomicrophone),
                    contentDescription = "без звука",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoControls(
    uiState: VideoUiState,
    onGalleryClick: () -> Unit,
    onToggleRecord: () -> Unit,
    onSwitchCamera: () -> Unit,
    horizontal: Boolean = false
) {
    if (horizontal) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onGalleryClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.gallery),
                contentDescription = "галерея",
                tint = MaterialTheme.colorScheme.background,
                modifier = Modifier.size(28.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
                .clickable(
                    enabled = uiState == VideoUiState.READY || uiState == VideoUiState.RECORDING,
                    onClick = onToggleRecord
                ),
            contentAlignment = Alignment.Center
        ) {
            if (uiState == VideoUiState.RECORDING) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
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
                .clickable(
                    enabled = uiState == VideoUiState.READY || uiState == VideoUiState.RECORDING,
                    onClick = onSwitchCamera
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.camera_side),
                contentDescription = "перевернуть камеру",
                tint = MaterialTheme.colorScheme.background
            )
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(
                        enabled = uiState == VideoUiState.READY || uiState == VideoUiState.RECORDING,
                        onClick = onSwitchCamera
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.camera_side),
                    contentDescription = "перевернуть камеру",
                    tint = MaterialTheme.colorScheme.background
                )
            }
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
                    .clickable(
                        enabled = uiState == VideoUiState.READY || uiState == VideoUiState.RECORDING,
                        onClick = onToggleRecord
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (uiState == VideoUiState.RECORDING) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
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
                    .clickable(onClick = onGalleryClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.gallery),
                    contentDescription = "галерея",
                    tint = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(28.dp)
                )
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
            onGalleryClick = {},
            initialState = VideoUiState.READY
        )
    }
}