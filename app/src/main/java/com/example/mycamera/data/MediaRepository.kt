package com.example.mycamera.data

import android.net.Uri

class MediaRepository {
    suspend fun loadMedia(): List<MediaItem> {
        val now = System.currentTimeMillis()
        return listOf(
            MediaItem(Uri.parse("content://test/photo1"), MediaType.PHOTO, now - 1_000),
            MediaItem(Uri.parse("content://test/video1"), MediaType.VIDEO, now - 2_000, 83_000),
            MediaItem(Uri.parse("content://test/photo2"), MediaType.PHOTO, now - 3_000),
            MediaItem(Uri.parse("content://test/photo3"), MediaType.PHOTO, now - 86_400_000), // вчера
            MediaItem(Uri.parse("content://test/video2"), MediaType.VIDEO, now - 86_401_000, 154_000)
        )
    }
}