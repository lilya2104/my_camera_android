package com.example.mycamera.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.camera.video.FallbackStrategy
import com.example.mycamera.data.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val mediaRepository: MediaRepository
) {
    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var pendingRelease = false
    private var switchingCamera = false

    // фоновый поток для съемки
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    private val _zoomState = MutableStateFlow<ZoomState?>(null)
    val zoomState: StateFlow<ZoomState?> = _zoomState

    private val _isFrontCamera = MutableStateFlow(false)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera

    private val _cameraReady = MutableStateFlow(false)
    val cameraReady: StateFlow<Boolean> = _cameraReady

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording

    private var cameraSide: Int = CameraSelector.LENS_FACING_BACK

    fun start(previewView: PreviewView) {
        // объект для доступа к камере (поднятие камеры, привязка, отвязка)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        // слушает и когда камера будет готова выполнит код внутри
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get() // запись в переменную чтоб использовать во всем контроллере
                bindUseCases(previewView) // привязать камеру к жизненному циклу приложения
            } catch (e: Exception) {
                android.util.Log.e("CameraController", "start failed: ${e.message}", e)
                _cameraReady.value = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindUseCases(previewView: PreviewView) {
        val provider = cameraProvider ?: return
        try {
            _cameraReady.value = false
            provider.unbindAll()

            val cameraSelector = CameraSelector.Builder().requireLensFacing(cameraSide).build()
            val qualitySelector = QualitySelector.fromOrderedList(
                listOf(Quality.FHD, Quality.HD, Quality.SD),
                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
            )
            val recorder = Recorder.Builder()
                .setQualitySelector(qualitySelector)
                .setAspectRatio(androidx.camera.core.AspectRatio.RATIO_4_3)
                .build()
            preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val resolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()

            imageCapture = ImageCapture.Builder().setResolutionSelector(resolutionSelector).build()
            videoCapture = VideoCapture.withOutput(recorder)

            camera = provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture, videoCapture)
            camera?.cameraInfo?.zoomState?.removeObservers(lifecycleOwner)
            camera?.cameraInfo?.zoomState?.observe(lifecycleOwner) { state ->
                _zoomState.value = state
            }
            _isFrontCamera.value = cameraSide == CameraSelector.LENS_FACING_FRONT
            _cameraReady.value = true
        } catch (e: Exception) {
            android.util.Log.e("CameraController", "bindUseCases failed for side=$cameraSide: ${e.message}", e)
            _cameraReady.value = false
        }
    }

    fun switchCamera(previewView: PreviewView) {
        cameraSide = if (cameraSide == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        bindUseCases(previewView)
    }
    fun switchCameraInVideo() {
        if (switchingCamera) return

        val provider = cameraProvider ?: return
        val currentVideoCapture = videoCapture ?: return
        val currentPreview = preview ?: return

        switchingCamera = true
        val oldCameraSide = cameraSide

        try {
            val newCameraSide = if (cameraSide == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            val newSelector = CameraSelector.Builder().requireLensFacing(newCameraSide).build()

            provider.unbindAll()

            camera = provider.bindToLifecycle(
                lifecycleOwner, newSelector, currentPreview, currentVideoCapture
            )
            cameraSide = newCameraSide
            _isFrontCamera.value = cameraSide == CameraSelector.LENS_FACING_FRONT
        } catch (e: Exception) {
            cameraSide = oldCameraSide
            val oldSelector = CameraSelector.Builder().requireLensFacing(oldCameraSide).build()
            camera = provider.bindToLifecycle(
                lifecycleOwner, oldSelector, currentPreview, currentVideoCapture
            )
        } finally {
            switchingCamera = false
        }
    }

    fun setZoom(ratio: Float) {
        val cam = camera ?: return
        val zoomState = cam.cameraInfo.zoomState.value ?: return
        val clamped = ratio.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        cam.cameraControl.setZoomRatio(clamped)
    }

    fun focus(previewView: PreviewView, x: Float, y: Float) {
        val cam = camera ?: return
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point).build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    fun takePhoto(onResult: (Result<Uri>) -> Unit) {
        val capture = imageCapture ?: run {
            onResult(Result.failure(IllegalStateException("камера не готова")))
            return
        }
        val uri = mediaRepository.createPhotoUri() ?: run {
            onResult(Result.failure(IllegalStateException("не удалось создать фото")))
            return
        }
        val stream = mediaRepository.openOutputStream(uri) ?: run {
            mediaRepository.cancelPending(uri)
            onResult(Result.failure(IllegalStateException("не удалось открыть поток")))
            return
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(stream).build()

        capture.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                mediaRepository.finishPending(uri)
                onResult(Result.success(uri))
            }
            override fun onError(exception: ImageCaptureException) {
                mediaRepository.cancelPending(uri)
                onResult(Result.failure(exception))
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        withAudio: Boolean,
        onEvent: (VideoRecordEvent) -> Unit
    ): Boolean {
        if (recording != null) return false

        val capture = videoCapture ?: return false
        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "VID_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MyCamera")
        }
        val outputOptions = MediaStoreOutputOptions
            .Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(contentValues)
            .build()
        val pendingRecording = capture.output.prepareRecording(context, outputOptions)
            .asPersistentRecording()
        val activeRecording = if (withAudio) pendingRecording.withAudioEnabled() else pendingRecording

        recording = activeRecording.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    _isRecording.value = true
                    onEvent(event)
                }
                is VideoRecordEvent.Finalize -> {
                    _isRecording.value = false
                    recording = null

                    onEvent(event)

                    if (pendingRelease) {
                        pendingRelease = false
                        release()
                    }
                }
                else -> onEvent(event)
            }
        }
        return true
    }

    fun stopRecording() {
        recording?.stop()
    }
    fun stopRecordingAndRelease() {
        if (recording != null) {
            pendingRelease = true
            recording?.stop()
        } else {
            release()
        }
    }

    // освободление ресурсов
    fun release() {
        recording?.stop()
        recording = null
        cameraProvider?.let { provider ->
            preview?.let { provider.unbind(it) }
            imageCapture?.let { provider.unbind(it) }
            videoCapture?.let { provider.unbind(it) }
        }
        preview = null
        imageCapture = null
        videoCapture = null
        camera = null
        _cameraReady.value = false
        executor.shutdown()
    }
}










