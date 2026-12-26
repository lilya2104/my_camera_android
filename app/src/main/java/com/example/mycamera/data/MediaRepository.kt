package com.example.mycamera.data

import android.net.Uri
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    fun observeMedia(): Flow<List<MediaItem>>
    suspend fun loadMedia(): List<MediaItem>
    suspend fun findMedia(uri: String): MediaItem?
    suspend fun deleteMedia(uri: String): Result<Unit>

    fun createPhotoUri(): Uri?
    fun createVideoUri(): Uri?

    fun openOutputStream(uri: Uri): OutputStream?

    fun finishPending(uri: Uri)
    fun cancelPending(uri: Uri)
}