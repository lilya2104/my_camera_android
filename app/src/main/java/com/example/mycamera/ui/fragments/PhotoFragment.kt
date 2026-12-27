package com.example.mycamera.ui.fragments

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.mycamera.camera.CameraController
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.example.mycamera.R
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.mycamera.data.MediaRepository
import com.example.mycamera.data.MediaRepositoryImpl
import com.example.mycamera.data.MediaType
import com.example.mycamera.ui.components.ModeSwitcher
import com.example.mycamera.ui.theme.MyCameraTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoFragment(
    onVideoClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository: MediaRepository = remember { MediaRepositoryImpl(context) }
    val cameraController = remember { CameraController(context, lifecycleOwner, repository) }
    val mediaList by remember(repository) {
        repository.observeMedia()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val latestElementGallery = mediaList.firstOrNull()

    var mode by remember { mutableStateOf(MediaType.PHOTO) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var flash by remember { mutableStateOf(false) }
    val flashAlpha by animateFloatAsState(
        targetValue = if (flash) 0.2f else 0f,
        animationSpec = tween(durationMillis = 150)
    )
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1000)
            focusPoint = null
        }
    }
    LaunchedEffect(flash) {
        if (flash) {
            delay(300)
            flash = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { cameraController.release() }
    }

    Scaffold(
        Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModeSwitcher(
                selected = mode,
                onSelect = { newMode ->
                    mode = newMode
                    if (newMode == MediaType.VIDEO) onVideoClick()
                },
                modifier = Modifier.padding(top = 60.dp)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Spacer(Modifier.height(42.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = {ctx ->
                        PreviewView(ctx).also { view ->
                            previewView = view
                            cameraController.start(view)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                focusPoint = offset
                                previewView?.let { cameraController.focus(it, offset.x, offset.y) }
                            }
                        }
                )
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(Color.White.copy(alpha = flashAlpha))
                )
                focusPoint?.let { point ->
                    val density = LocalDensity.current
                    val sizePx = with(density) { 64.dp.toPx() }
                    val offsetX = (point.x - sizePx / 2).roundToInt()
                    val offsetY = (point.y - sizePx / 2).roundToInt()
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(offsetX, offsetY) }
                            .size(64.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(48.dp))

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
                ) {
                    if (latestElementGallery != null) {
                        AsyncImage(
                            model = latestElementGallery.uri,
                            contentDescription = "последнее фото",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(enabled = !isSaving) {
                                isSaving = true
                                flash = true
                                cameraController.takePhoto { result ->
                                    isSaving = false
                                }
                            }
                    )
                }

                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable {
                            previewView?.let { cameraController.switchCamera(it) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.camera_side),
                        contentDescription = "перевернуть камеру",
                        tint = MaterialTheme.colorScheme.background
                    )
                }
            }
        }
    }
}



@Preview(
    showSystemUi = true,
    name = "photo screen"
)
@Composable
private fun PreviewRegister() {
    MyCameraTheme {
        PhotoFragment (
            onVideoClick = {},
            onGalleryClick = {}
        )
    }
}