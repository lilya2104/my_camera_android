package com.example.mycamera.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.OutputStream

class MediaRepositoryImpl(private val context: Context) : MediaRepository {
    // нужен для общения приложения с mediastore
    private val resolver: ContentResolver = context.contentResolver

    companion object {
        const val PHOTO_PATH = "Pictures/MyCamera"
        const val VIDEO_PATH = "Movies/MyCamera"
    }

    // подписывается на изменения mediastore
    override fun observeMedia(): Flow<List<MediaItem>> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        // наблюдатели на коллекции фото и видео
        resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
        resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        trySend(Unit)

        awaitClose { resolver.unregisterContentObserver(observer) }
    }.map { loadMedia() }.flowOn(Dispatchers.IO)

    override suspend fun loadMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val photos = queryImages()
        val videos = queryVideos()
        (photos + videos).sortedByDescending { it.dateCreated }

    }

    override suspend fun findMedia(uri: String): MediaItem? = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        resolver.query(parsed, arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.Video.VideoColumns.DURATION
        ), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            val mime = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)) ?: ""
            val dateAdded = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED))
            val width = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH))
            val height = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT))
            val duration = if (mime.startsWith("video/")) {
                cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.VideoColumns.DURATION))
            } else null
            MediaItem(
                uri = parsed,
                type = if (mime.startsWith("video/")) MediaType.VIDEO else MediaType.PHOTO,
                dateCreated = dateAdded * 1000L,
                duration = duration,
                width = width,
                height = height
            )
        }
    }

    private fun queryImages(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        // какие коллонки вернуть
        val fields = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT)
        // в нужной папке
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        // все вложенные пути
        val selectionArgs = arrayOf("$PHOTO_PATH/")
        // сортировка по дате добавления от новых к старым
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        resolver.query( // запрос
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            fields, selection, selectionArgs, sortOrder
        )?.use { cursor -> // ответ типа таблицы с колонками
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateAdded = cursor.getLong(dateCol)
                val width = cursor.getInt(wCol)
                val height = cursor.getInt(hCol)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                result.add(MediaItem(uri, MediaType.PHOTO, dateAdded*1000L, width = width, height = height))
            }
        }
        return result
    }
    private fun queryVideos(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        // какие коллонки вернуть
        val fields = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT)
        // в нужной папке
        val selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
        // все вложенные пути
        val selectionArgs = arrayOf("$VIDEO_PATH/")
        // сортировка по дате добавления от новых к старым
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        resolver.query( // запрос
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            fields, selection, selectionArgs, sortOrder
        )?.use { cursor -> // ответ типа таблицы с колонками
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val DurCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateAdded = cursor.getLong(dateCol)
                val duration = cursor.getLong(DurCol)
                val width = cursor.getInt(wCol)
                val height = cursor.getInt(hCol)
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                result.add(MediaItem(uri, MediaType.VIDEO, dateAdded*1000L, duration, width, height))
            }
        }
        return result
    }

    // нужен для создания новой записи для фото в mediastore
    override fun createPhotoUri(): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, PHOTO_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        return resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    }
    // нужен для создания новой записи для видео в mediastore
    override fun createVideoUri(): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "VID_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, VIDEO_PATH)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        return resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
    }

    // поток для записи байтов в файл
    override fun openOutputStream(uri: Uri): OutputStream? = resolver.openOutputStream(uri)

    override fun finishPending(uri: Uri) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        resolver.update(uri, values, null, null)
    }

    // если запись не удалась - удаление
    override fun cancelPending(uri: Uri) {
        resolver.delete(uri, null, null)
    }

    override suspend fun deleteMedia(uri: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val deleted = resolver.delete(Uri.parse(uri), null, null)
            if (deleted <= 0) error("файл не найден")
        }
    }
}