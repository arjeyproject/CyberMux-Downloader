package com.example.core

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExportedMediaResult(
    val filePath: String?,
    val contentUri: String?,
    val mimeType: String,
    val sizeBytes: Long
)

/**
 * Handles Android 10-15+ Scoped Storage (MediaStore) exports so downloaded media appears
 * immediately in Gallery/Music apps without broad storage permissions, and manages the
 * isolated Private Vault directory (with .nomedia protection).
 */
@Singleton
class MediaStoreExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun getTempWorkspaceDir(taskId: String): File {
        val safeId = taskId.replace(Regex("""[^a-zA-Z0-9_\-]"""), "_")
        val root = File(context.cacheDir, "downloads").apply { mkdirs() }
        val dir = File(root, safeId)
        require(dir.canonicalPath.startsWith(root.canonicalPath + File.separator)) {
            "Invalid task workspace path"
        }
        return dir.apply { mkdirs() }
    }

    fun getVaultDir(): File {
        val vaultDir = File(context.filesDir, "vault").apply { mkdirs() }
        val noMedia = File(vaultDir, ".nomedia")
        if (!noMedia.exists()) {
            runCatching { noMedia.createNewFile() }
        }
        return vaultDir
    }

    suspend fun exportMediaFile(
        sourceFile: File,
        displayTitle: String,
        subfolder: String,
        saveToVault: Boolean
    ): ExportedMediaResult = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            throw IOException("Downloaded media file not found: ${sourceFile.name}")
        }

        val extension = sourceFile.extension.lowercase(Locale.US).ifBlank { "mp4" }
        val mimeType = resolveMimeType(extension)
        val safeTitle = UrlParser.sanitizeFileName(displayTitle, fallback = "cybermux_media")
        val targetFileName = "$safeTitle.$extension"
        val finalSize = sourceFile.length()

        if (saveToVault) {
            val vaultDir = getVaultDir()
            val vaultFile = File(vaultDir, "${UUID.randomUUID()}.$extension")
            require(vaultFile.canonicalPath.startsWith(vaultDir.canonicalPath + File.separator)) {
                "Vault path escape detected"
            }
            sourceFile.inputStream().use { input ->
                vaultFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            return@withContext ExportedMediaResult(
                filePath = vaultFile.absolutePath,
                contentUri = Uri.fromFile(vaultFile).toString(),
                mimeType = mimeType,
                sizeBytes = finalSize
            )
        }

        val safeSubfolder = subfolder.replace(Regex("""[\\/:*?"<>|.]"""), "").trim().ifBlank { "CyberMux" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportViaMediaStoreQPlus(sourceFile, targetFileName, mimeType, safeSubfolder, finalSize)
        } else {
            exportLegacyPublicDirectory(sourceFile, targetFileName, mimeType, safeSubfolder, finalSize)
        }
    }

    // Only invoked when SDK_INT >= Q (see exportMediaFile); MediaStore.Downloads is API 29+.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun exportViaMediaStoreQPlus(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        subfolder: String,
        sizeBytes: Long
    ): ExportedMediaResult {
        val resolver = context.contentResolver
        val (collectionUri, baseRelativeDir) = when {
            mimeType.startsWith("video/") ->
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                    "${Environment.DIRECTORY_MOVIES}/$subfolder"
            mimeType.startsWith("audio/") ->
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                    "${Environment.DIRECTORY_MUSIC}/$subfolder"
            else ->
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                    "${Environment.DIRECTORY_DOWNLOADS}/$subfolder"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, baseRelativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val insertedUri = resolver.insert(collectionUri, values)
            ?: throw IOException("Failed to create MediaStore entry for $fileName")

        try {
            resolver.openOutputStream(insertedUri)?.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IOException("Unable to open MediaStore output stream")

            val completeValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(insertedUri, completeValues, null, null)

            return ExportedMediaResult(
                filePath = "$baseRelativeDir/$fileName",
                contentUri = insertedUri.toString(),
                mimeType = mimeType,
                sizeBytes = sizeBytes
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(insertedUri, null, null) }
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacyPublicDirectory(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        subfolder: String,
        sizeBytes: Long
    ): ExportedMediaResult {
        val baseDir = when {
            mimeType.startsWith("video/") ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            mimeType.startsWith("audio/") ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            else ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }
        val targetDir = File(baseDir, subfolder).apply { mkdirs() }
        val destination = uniqueDestinationFile(targetDir, fileName)
        sourceFile.inputStream().use { input ->
            destination.outputStream().use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }
        MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf(mimeType), null)
        return ExportedMediaResult(
            filePath = destination.absolutePath,
            contentUri = Uri.fromFile(destination).toString(),
            mimeType = mimeType,
            sizeBytes = sizeBytes
        )
    }

    suspend fun deleteExportedMedia(filePath: String?, contentUri: String?, isVault: Boolean) =
        withContext(Dispatchers.IO) {
            if (isVault && !filePath.isNullOrBlank()) {
                val vaultDir = getVaultDir()
                val target = File(filePath)
                if (target.canonicalPath.startsWith(vaultDir.canonicalPath + File.separator)) {
                    runCatching { target.delete() }
                }
                return@withContext
            }

            if (!contentUri.isNullOrBlank() && contentUri.startsWith("content://")) {
                runCatching { context.contentResolver.delete(Uri.parse(contentUri), null, null) }
            } else if (!filePath.isNullOrBlank()) {
                val file = File(filePath)
                if (file.exists() && file.isFile) {
                    runCatching { file.delete() }
                }
            }
        }

    fun cleanupTempWorkspace(taskId: String) {
        runCatching {
            val dir = getTempWorkspaceDir(taskId)
            dir.deleteRecursively()
        }
    }

    private fun uniqueDestinationFile(dir: File, fileName: String): File {
        val baseName = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "")
        var candidate = File(dir, fileName)
        var counter = 1
        while (candidate.exists()) {
            val suffix = if (ext.isNotEmpty()) "_$counter.$ext" else "_$counter"
            candidate = File(dir, "$baseName$suffix")
            counter++
        }
        return candidate
    }

    fun resolveMimeType(extension: String): String {
        return when (extension.lowercase(Locale.US)) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "opus" -> "audio/opus"
            "flac" -> "audio/flac"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                ?: "application/octet-stream"
        }
    }
}
