package com.example.mycamera.data

import android.net.Uri
import kotlin.time.Duration

enum class MediaType { PHOTO, VIDEO }

data class MediaItem(
    val uri: Uri,
    val type: MediaType,
    val dateCreated: Long,
    val duration: Long? = null
)
