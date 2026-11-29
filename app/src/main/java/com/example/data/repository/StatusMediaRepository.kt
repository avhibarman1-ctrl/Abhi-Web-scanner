package com.example.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.AppDatabase
import com.example.data.local.SavedMediaEntity
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class StatusMediaItem(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val isAlreadySaved: Boolean = false,
)

class StatusMediaRepository(
    private val context: Context,
    database: AppDatabase,
) {
    private val savedMediaDao = database.savedMediaDao()

    val savedMediaFlow: Flow<List<SavedMediaEntity>> = savedMediaDao.observeAll()

    fun suggestedWhatsAppStatusInitialUri(): Uri? {
        return runCatching {
            DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            )
        }.getOrNull()
    }

    fun persistFolderPermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
    }

    suspend fun loadAccessibleStatusMedia(treeUriString: String?): List<StatusMediaItem> =
        withContext(Dispatchers.IO) {
            if (treeUriString.isNullOrBlank()) return@withContext emptyList()
            val treeUri = Uri.parse(treeUriString)
            val rootDir = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
            if (!rootDir.exists() || !rootDir.canRead()) return@withContext emptyList()

            val savedNames = savedMediaDao.getAll().map { it.displayName }.toSet()

            rootDir.listFiles()
                .asSequence()
                .filter { file ->
                    file.isFile &&
                        file.name != null &&
                        !file.name!!.startsWith(".") &&
                        isSupportedStatusMedia(file.type, file.name!!)
                }
                .map { file ->
                    val name = file.name ?: "status_item"
                    val mime = file.type ?: guessMimeType(name)
                    val isVideo = mime.startsWith("video/")
                    StatusMediaItem(
                        uri = file.uri,
                        displayName = name,
                        mimeType = mime,
                        isVideo = isVideo,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified(),
                        isAlreadySaved = savedNames.contains(name),
                    )
                }
                .sortedByDescending { it.lastModified }
                .toList()
        }

    suspend fun saveMediaToDevice(
        sourceUri: Uri,
        displayName: String,
        mimeType: String,
    ): Result<SavedMediaEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedMime = mimeType.ifBlank { guessMimeType(displayName) }
            val isVideo = resolvedMime.startsWith("video/")
            val safeFileName = sanitizeFileName(displayName, isVideo)

            val savedUri: Uri
            var finalSize = 0L

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isVideo) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val relDir = if (isVideo) {
                    "${Environment.DIRECTORY_MOVIES}/AbhiWebScanner"
                } else {
                    "${Environment.DIRECTORY_PICTURES}/AbhiWebScanner"
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val inserted = context.contentResolver.insert(collection, values)
                    ?: throw IllegalStateException("Unable to create MediaStore destination")

                try {
                    context.contentResolver.openInputStream(sourceUri)?.use { input ->
                        context.contentResolver.openOutputStream(inserted)?.use { output ->
                            finalSize = input.copyTo(output)
                        } ?: throw IllegalStateException("Unable to open output stream")
                    } ?: throw IllegalStateException("Unable to read source media")

                    val readyValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    context.contentResolver.update(inserted, readyValues, null, null)
                } catch (t: Throwable) {
                    context.contentResolver.delete(inserted, null, null)
                    throw t
                }
                savedUri = inserted
            } else {
                @Suppress("DEPRECATION")
                val baseDir = Environment.getExternalStoragePublicDirectory(
                    if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                )
                val targetFolder = File(baseDir, "AbhiWebScanner").apply { mkdirs() }
                val destFile = File(targetFolder, safeFileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        finalSize = input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Unable to read source media")

                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf(resolvedMime),
                    null,
                )
                savedUri = Uri.fromFile(destFile)
            }

            val entity = SavedMediaEntity(
                contentUri = savedUri.toString(),
                displayName = displayName,
                mimeType = resolvedMime,
                isVideo = isVideo,
                sizeBytes = finalSize,
            )
            val newId = savedMediaDao.insert(entity)
            entity.copy(id = newId)
        }
    }

    suspend fun deleteSavedMedia(entity: SavedMediaEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(entity.contentUri)
            when (uri.scheme) {
                "content" -> {
                    context.contentResolver.delete(uri, null, null)
                }
                "file" -> {
                    uri.path?.let { File(it).delete() }
                }
            }
            savedMediaDao.deleteById(entity.id)
        }
    }

    suspend fun reconcileSavedMedia() = withContext(Dispatchers.IO) {
        val all = savedMediaDao.getAll()
        all.forEach { item ->
            val uri = Uri.parse(item.contentUri)
            val exists = when (uri.scheme) {
                "file" -> uri.path?.let { File(it).exists() } ?: false
                "content" -> runCatching {
                    context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)
                        ?.use { it.moveToFirst() } ?: false
                }.getOrDefault(false)
                else -> false
            }
            if (!exists) {
                savedMediaDao.deleteById(item.id)
            }
        }
    }

    fun buildShareIntent(uriString: String, mimeType: String): Intent {
        val uri = Uri.parse(uriString)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share media").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun isSupportedStatusMedia(mimeType: String?, fileName: String): Boolean {
        if (mimeType != null && (mimeType.startsWith("image/") || mimeType.startsWith("video/"))) {
            return true
        }
        val lower = fileName.lowercase()
        return lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".png") ||
            lower.endsWith(".webp") ||
            lower.endsWith(".mp4") ||
            lower.endsWith(".3gp") ||
            lower.endsWith(".mkv")
    }

    private fun guessMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".mp4") -> "video/mp4"
            lower.endsWith(".3gp") -> "video/3gpp"
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            else -> "image/jpeg"
        }
    }

    private fun sanitizeFileName(rawName: String, isVideo: Boolean): String {
        val base = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val stamp = System.currentTimeMillis()
        val ext = if (isVideo) ".mp4" else ".jpg"
        return if (base.contains('.')) "AWS_${stamp}_$base" else "AWS_${stamp}_$base$ext"
    }
}
