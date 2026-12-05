package com.example.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object ImageStorageUtil {
    /**
     * Copies selected image Uri from Android Photo/File Picker into internal storage
     * and returns the local file path string. Safe for Coil AsyncImage display.
     */
    fun saveImageFromUri(context: Context, uri: Uri, prefix: String = "img"): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val imagesFolder = File(context.filesDir, "app_images").apply {
                if (!exists()) mkdirs()
            }
            val fileName = "${prefix}_${System.currentTimeMillis()}.jpg"
            val destFile = File(imagesFolder, fileName)
            destFile.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Downloads and caches a remote image locally for offline availability.
     * Returns the absolute local file path, or null if download failed.
     */
    suspend fun cacheRemoteImageLocally(context: Context, imageUrl: String, prefix: String = "offline"): String? {
        if (imageUrl.isBlank()) return null
        // If already a local file path
        if (imageUrl.startsWith("/") || imageUrl.startsWith("file://")) {
            return imageUrl
        }
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            return null
        }

        return withContext(Dispatchers.IO) {
            try {
                val imagesFolder = File(context.filesDir, "offline_images").apply {
                    if (!exists()) mkdirs()
                }
                val safeName = "${prefix}_${imageUrl.hashCode().toString().replace("-", "n")}.jpg"
                val destFile = File(imagesFolder, safeName)
                if (destFile.exists() && destFile.length() > 0) {
                    return@withContext destFile.absolutePath
                }

                val url = URL(imageUrl)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                }
                connection.connect()

                if (connection.responseCode in 200..299) {
                    connection.inputStream.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (destFile.exists() && destFile.length() > 0) {
                        return@withContext destFile.absolutePath
                    }
                }
                null
            } catch (e: Exception) {
                android.util.Log.w("ImageStorageUtil", "Failed to cache remote image: $imageUrl", e)
                null
            }
        }
    }
}
