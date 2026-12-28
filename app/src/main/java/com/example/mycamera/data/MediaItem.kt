package com.example.mycamera.data

import android.net.Uri

enum class MediaType { PHOTO, VIDEO }

data class MediaItem(
    val uri: Uri,
    val type: MediaType,
    val dateCreated: Long,
    val duration: Long? = null,
    val width: Int = 0,
    val height: Int = 0
)
