package com.example.data.model

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.widget.Toast

data class Tutorial(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val videoType: String = TutorialLinkUtil.TYPE_YOUTUBE,
    val category: String = "সাধারণ",
    val published: Boolean = true,
    val displayOrder: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val createdBy: String = ""
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "title" to title,
            "description" to description,
            "videoUrl" to videoUrl,
            "thumbnailUrl" to thumbnailUrl,
            "videoType" to videoType,
            "category" to category,
            "published" to published,
            "displayOrder" to displayOrder,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt,
            "createdBy" to createdBy
        )
    }

    companion object {
        fun fromMap(id: String, map: Map<String, Any?>): Tutorial {
            val vUrl = map["videoUrl"] as? String ?: ""
            val detectedType = (map["videoType"] as? String)?.takeIf { it.isNotBlank() }
                ?: TutorialLinkUtil.detectVideoType(vUrl)

            val rawThumb = map["thumbnailUrl"] as? String ?: ""
            val effectiveThumb = TutorialLinkUtil.getAutoThumbnail(vUrl, rawThumb)

            return Tutorial(
                id = id,
                title = map["title"] as? String ?: "",
                description = map["description"] as? String ?: "",
                videoUrl = vUrl,
                thumbnailUrl = effectiveThumb,
                videoType = detectedType,
                category = map["category"] as? String ?: "সাধারণ",
                published = map["published"] as? Boolean ?: true,
                displayOrder = (map["displayOrder"] as? Number)?.toInt() ?: 1,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                createdBy = map["createdBy"] as? String ?: ""
            )
        }
    }
}

object TutorialLinkUtil {
    const val TYPE_YOUTUBE = "youtube"
    const val TYPE_FACEBOOK = "facebook"
    const val TYPE_GOOGLE_DRIVE = "google_drive"
    const val TYPE_DIRECT = "direct"
    const val TYPE_UNKNOWN = "unknown"

    fun detectVideoType(url: String): String {
        val trimmed = url.trim().lowercase()
        return when {
            trimmed.contains("youtube.com") || trimmed.contains("youtu.be") -> TYPE_YOUTUBE
            trimmed.contains("facebook.com") || trimmed.contains("fb.watch") || trimmed.contains("fb.com") -> TYPE_FACEBOOK
            trimmed.contains("drive.google.com") -> TYPE_GOOGLE_DRIVE
            trimmed.endsWith(".mp4") || trimmed.endsWith(".m4v") || trimmed.endsWith(".webm") ||
                trimmed.endsWith(".mkv") || trimmed.contains(".mp4?") -> TYPE_DIRECT
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> TYPE_DIRECT
            else -> TYPE_UNKNOWN
        }
    }

    fun getVideoTypeDisplayLabel(type: String): String {
        return when (type) {
            TYPE_YOUTUBE -> "YouTube"
            TYPE_FACEBOOK -> "Facebook"
            TYPE_GOOGLE_DRIVE -> "Google Drive"
            TYPE_DIRECT -> "Direct Video"
            else -> "ভিডিও"
        }
    }

    fun extractYouTubeVideoId(url: String): String? {
        try {
            val trimmed = url.trim()
            if (trimmed.contains("youtu.be/")) {
                return trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("&").substringBefore("/")
            }
            if (trimmed.contains("watch?v=")) {
                return trimmed.substringAfter("watch?v=").substringBefore("&").substringBefore("#")
            }
            if (trimmed.contains("embed/")) {
                return trimmed.substringAfter("embed/").substringBefore("?").substringBefore("&")
            }
            if (trimmed.contains("shorts/")) {
                return trimmed.substringAfter("shorts/").substringBefore("?").substringBefore("&")
            }
        } catch (e: Exception) {
            // ignore
        }
        return null
    }

    fun getAutoThumbnail(url: String, explicitThumbnail: String?): String {
        if (!explicitThumbnail.isNullOrBlank()) return explicitThumbnail.trim()
        val type = detectVideoType(url)
        if (type == TYPE_YOUTUBE) {
            val yId = extractYouTubeVideoId(url)
            if (!yId.isNullOrBlank()) {
                return "https://img.youtube.com/vi/$yId/hqdefault.jpg"
            }
        }
        return ""
    }

    fun extractGoogleDriveFileId(url: String): String? {
        try {
            val trimmed = url.trim()
            if (trimmed.contains("/file/d/")) {
                return trimmed.substringAfter("/file/d/").substringBefore("/").substringBefore("?")
            }
            if (trimmed.contains("id=")) {
                return trimmed.substringAfter("id=").substringBefore("&")
            }
            if (trimmed.contains("/open?id=")) {
                return trimmed.substringAfter("/open?id=").substringBefore("&")
            }
            if (trimmed.contains("/d/")) {
                return trimmed.substringAfter("/d/").substringBefore("/").substringBefore("?")
            }
        } catch (e: Exception) {
            // ignore
        }
        return null
    }

    fun getGoogleDriveDirectStreamUrl(url: String): String {
        val fileId = extractGoogleDriveFileId(url)
        return if (!fileId.isNullOrBlank()) {
            "https://drive.google.com/uc?export=download&id=$fileId"
        } else {
            url.trim()
        }
    }

    @Suppress("DEPRECATION")
    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = cm?.activeNetworkInfo
            activeNetwork != null && activeNetwork.isConnected
        } catch (e: Exception) {
            true
        }
    }

    fun launchExternalVideo(context: Context, url: String, videoType: String) {
        if (!isNetworkAvailable(context)) {
            Toast.makeText(context, "ইন্টারনেট সংযোগ নেই। টিউটোরিয়াল দেখতে ইন্টারনেট সংযোগ চালু করুন।", Toast.LENGTH_LONG).show()
            return
        }
        val trimmed = url.trim()
        if (trimmed.isBlank() || (!trimmed.startsWith("http://") && !trimmed.startsWith("https://"))) {
            Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
            return
        }

        when (videoType) {
            TYPE_YOUTUBE -> {
                val yId = extractYouTubeVideoId(trimmed)
                var opened = false
                if (!yId.isNullOrBlank()) {
                    try {
                        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$yId"))
                        context.startActivity(appIntent)
                        opened = true
                    } catch (e: Exception) {
                        opened = false
                    }
                }
                if (!opened) {
                    try {
                        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                            setPackage("com.google.android.youtube")
                        }
                        context.startActivity(appIntent)
                        opened = true
                    } catch (e: Exception) {
                        opened = false
                    }
                }
                if (!opened) {
                    try {
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
                        context.startActivity(webIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            TYPE_FACEBOOK -> {
                var opened = false
                try {
                    val fbIntent = Intent(Intent.ACTION_VIEW, Uri.parse("fb://facewebmodal/f?href=" + Uri.encode(trimmed))).apply {
                        setPackage("com.facebook.katana")
                    }
                    context.startActivity(fbIntent)
                    opened = true
                } catch (e: Exception) {
                    opened = false
                }
                if (!opened) {
                    try {
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
                        context.startActivity(webIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            else -> {
                try {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
                    context.startActivity(webIntent)
                } catch (e: Exception) {
                    Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
