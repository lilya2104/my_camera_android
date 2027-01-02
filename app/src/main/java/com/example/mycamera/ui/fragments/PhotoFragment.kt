package com.example.mycamera.ui.fragments

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.mycamera.camera.CameraController
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import com.example.mycamera.R
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextAlign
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
import com.example.mycamera.ui.components.hasPermission
import com.example.mycamera.ui.components.rememberPermissionState
import com.example.mycamera.ui.theme.MyCameraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(MediaType.PHOTO) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var currentZoom by remember { mutableStateOf(1f) }
    var flash by remember { mutableStateOf(false) }
    val zoomState by cameraController.zoomState.collectAsStateWithLifecycle()
    val flashAlpha by animateFloatAsState(
        targetValue = if (flash) 0.2f else 0f,
        animationSpec = tween(durationMillis = 150)
    )

    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1000)
            focusPoint = null
        }
    }
    LaunchedEffect(zoomState) {
        zoomState?.let { currentZoom = it.zoomRatio }
    }
    LaunchedEffect(flash) {
        if (flash) {
            delay(300)
            flash = false
        }
    }
    LaunchedEffect(Unit) {
        if (!cameraPermission.granted) {
            cameraPermission.request()
        }
    }
    DisposableEffect(Unit) {
        onDispose { cameraController.release() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()) {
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
                        if (newMode == MediaType.VIDEO) onVideoClick()
                    },
                    horizontal = true
                )
                Spacer(Modifier.width(32.dp))
                CameraPreviewBox(
                    onPreviewViewReady = { view ->
                        previewView = view
                        cameraController.start(view)
                    },
                    onTap = { offset ->
                        focusPoint = offset
                        previewView?.let { cameraController.focus(it, offset.x, offset.y) }
                    },
                    onZoom = { zoomChange ->
                        val min = zoomState?.minZoomRatio ?: 1f
                        val max = zoomState?.maxZoomRatio ?: 1f
                        currentZoom = (currentZoom * zoomChange).coerceIn(min, max)
                        cameraController.setZoom(currentZoom)
                    },
                    flashAlpha = flashAlpha,
                    focusPoint = focusPoint,
                    hasCameraPermission = cameraPermission.granted,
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
                    PhotoControls(
                        isSaving = isSaving,
                        onGalleryClick = onGalleryClick,
                        hasCameraPermission = cameraPermission.granted,
                        onCapture = {
                            isSaving = true
                            flash = true
                            cameraController.takePhoto { result ->
                                isSaving = false
                                scope.launch {
                                    val message = if (result.isSuccess) "фото сохранено" else "не удалось сохранить фото"
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        },
                        onSwitchCamera = {
                            previewView?.let { cameraController.switchCamera(it) }
                        }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ModeSwitcher(
                    selected = mode,
                    onSelect = { newMode ->
                        mode = newMode
                        if (newMode == MediaType.VIDEO) onVideoClick()
                    },
                    modifier = Modifier
                        .statusBarsPadding()
                )
                Spacer(Modifier.height(32.dp))
                CameraPreviewBox(
                    onPreviewViewReady = { view ->
                        previewView = view
                        cameraController.start(view)
                    },
                    onTap = { offset ->
                        focusPoint = offset
                        previewView?.let { cameraController.focus(it, offset.x, offset.y) }
                    },
                    onZoom = { zoomChange ->
                        val min = zoomState?.minZoomRatio ?: 1f
                        val max = zoomState?.maxZoomRatio ?: 1f
                        currentZoom = (currentZoom * zoomChange).coerceIn(min, max)
                        cameraController.setZoom(currentZoom)
                    },
                    flashAlpha = flashAlpha,
                    focusPoint = focusPoint,
                    hasCameraPermission = cameraPermission.granted,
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
                    PhotoControls(
                        isSaving = isSaving,
                        onGalleryClick = onGalleryClick,
                        hasCameraPermission = cameraPermission.granted,
                        onCapture = {
                            isSaving = true
                            flash = true
                            cameraController.takePhoto { result ->
                                isSaving = false
                                scope.launch {
                                    val message = if (result.isSuccess) "фото сохранено" else "не удалось сохранить фото"
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        },
                        onSwitchCamera = {
                            previewView?.let { cameraController.switchCamera(it) }
                        },
                        horizontal = true
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
            snackbar = { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        )
    }
}

@Composable
private fun CameraPreviewBox(
    onPreviewViewReady: (PreviewView) -> Unit,
    onTap: (Offset) -> Unit,
    onZoom: (Float) -> Unit,
    flashAlpha: Float,
    focusPoint: Offset?,
    hasCameraPermission: Boolean,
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
                factory = { ctx -> PreviewView(ctx).also { onPreviewViewReady(it) } },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { onTap(it) } }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            onZoom(zoomChange)
                        }
                    }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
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
        Box(
            modifier = Modifier
                .fillMaxSize()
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
}

@Composable
private fun PhotoControls(
    isSaving: Boolean,
    hasCameraPermission: Boolean,
    onGalleryClick: () -> Unit,
    onCapture: () -> Unit,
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
                .background(MaterialTheme.colorScheme.secondary),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(enabled = !isSaving && hasCameraPermission, onClick = onCapture)
            )
        }
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(enabled = hasCameraPermission, onClick = onSwitchCamera),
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
                    .clickable(enabled = hasCameraPermission, onClick = onSwitchCamera),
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
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(enabled = !isSaving && hasCameraPermission, onClick = onCapture)
                )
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