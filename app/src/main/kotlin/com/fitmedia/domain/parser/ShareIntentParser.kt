package com.fitmedia.domain.parser

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.fitmedia.data.model.ConversionJob
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ShareIntentParser {

    private val SUPPORTED_PREFIXES = listOf("audio/", "video/")

    fun parse(intent: Intent, context: Context, defaultTargetMb: Float): List<ConversionJob> {
        val uris = extractUris(intent)
        if (uris.isEmpty()) return emptyList()

        return uris.mapNotNull { uri ->
            val mimeType = resolveMimeType(context, uri) ?: return@mapNotNull null
            if (!isSupportedMimeType(mimeType)) return@mapNotNull null

            val resolvedUri = securifyUri(context, uri, intent)
            val fileName = resolveFileName(context, resolvedUri)
            val sizeMb = resolveFileSizeMb(context, resolvedUri)

            ConversionJob(
                id = UUID.randomUUID().toString(),
                uri = resolvedUri,
                fileName = fileName,
                originalSizeMb = sizeMb,
                mimeType = mimeType,
                targetSizeMb = defaultTargetMb
            )
        }
    }

    private fun extractUris(intent: Intent): List<Uri> {
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (uri != null) listOf(uri) else emptyList()
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) ?: emptyList()
            }
            else -> emptyList()
        }
    }

    /**
     * Attempt to take persistable URI permission. If that fails (some providers
     * don't support it), copy the file to app cache to preserve access.
     */
    private fun securifyUri(context: Context, uri: Uri, intent: Intent): Uri {
        try {
            val flags = intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
            if (flags != 0) {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            return uri
        } catch (_: SecurityException) {
            // Fallback: copy to cache
            return copyToCache(context, uri) ?: uri
        }
    }

    private fun copyToCache(context: Context, uri: Uri): Uri? {
        return try {
            val inputDir = File(context.cacheDir, "fitmedia/input")
            inputDir.mkdirs()
            val fileName = resolveFileName(context, uri)
            val destFile = File(inputDir, "${System.currentTimeMillis()}_$fileName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveFileName(context: Context, uri: Uri): String {
        // Try ContentResolver query first
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    val name = cursor.getString(nameIndex)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) { }

        // Fallback to URI path
        return uri.lastPathSegment ?: "unknown_file"
    }

    fun resolveFileSizeMb(context: Context, uri: Uri): Float {
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && cursor.moveToFirst()) {
                    val sizeBytes = cursor.getLong(sizeIndex)
                    if (sizeBytes > 0) return sizeBytes / (1024f * 1024f)
                }
            }
        } catch (_: Exception) { }

        // Fallback: try opening stream and counting bytes
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.available().toLong()
                if (bytes > 0) return bytes / (1024f * 1024f)
            }
        } catch (_: Exception) { }

        return 0f
    }

    fun resolveMimeType(context: Context, uri: Uri): String? {
        return context.contentResolver.getType(uri)
    }

    private fun isSupportedMimeType(mimeType: String): Boolean {
        return SUPPORTED_PREFIXES.any { mimeType.startsWith(it) }
    }
}
