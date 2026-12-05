package com.example.data.model

import android.graphics.Color as AndroidColor

data class Announcement(
    val id: String = "",
    val text: String = "",
    val isActive: Boolean = true,
    val order: Int = 1,
    val backgroundColor: String = "#1E293B",
    val textColor: String = "#F8FAFC",
    val fontSize: Int = 14,
    val scrollSpeed: Int = 20,
    val targetUrl: String = "",
    val eventType: String = "general",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val createdBy: String = "Admin"
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "text" to text,
            "isActive" to isActive,
            "order" to order,
            "backgroundColor" to backgroundColor,
            "textColor" to textColor,
            "fontSize" to fontSize,
            "scrollSpeed" to scrollSpeed,
            "targetUrl" to targetUrl,
            "eventType" to eventType,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt,
            "createdBy" to createdBy
        )
    }

    companion object {
        fun fromMap(id: String, map: Map<String, Any?>): Announcement {
            val rawBg = (map["backgroundColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: (map["bgColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: (map["bannerBackgroundColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: (map["bannerColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: "#1E293B"
            val rawText = (map["textColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: (map["fontColor"] as? String)?.takeIf { it.isNotBlank() }
                ?: "#F8FAFC"

            return Announcement(
                id = id,
                text = map["text"] as? String ?: "",
                isActive = map["isActive"] as? Boolean ?: true,
                order = (map["order"] as? Number)?.toInt() ?: 1,
                backgroundColor = rawBg,
                textColor = rawText,
                fontSize = (map["fontSize"] as? Number)?.toInt() ?: 14,
                scrollSpeed = (map["scrollSpeed"] as? Number)?.toInt() ?: 20,
                targetUrl = map["targetUrl"] as? String ?: "",
                eventType = (map["eventType"] as? String)?.takeIf { it.isNotBlank() } ?: "general",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                createdBy = map["createdBy"] as? String ?: "Admin"
            )
        }

        fun parseColorSafely(hexColor: String?, defaultColor: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color {
            if (hexColor.isNullOrBlank()) return defaultColor
            return try {
                var cleaned = hexColor.trim()
                if (cleaned.startsWith("0x", ignoreCase = true)) {
                    cleaned = cleaned.substring(2)
                } else if (cleaned.startsWith("#")) {
                    cleaned = cleaned.substring(1)
                }
                val expandedHex = when (cleaned.length) {
                    3 -> "FF${cleaned[0]}${cleaned[0]}${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}"
                    4 -> "${cleaned[0]}${cleaned[0]}${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}${cleaned[3]}${cleaned[3]}"
                    6 -> "FF$cleaned"
                    8 -> cleaned
                    else -> null
                }
                if (expandedHex != null) {
                    val argbLong = expandedHex.toLong(16)
                    androidx.compose.ui.graphics.Color(argbLong.toInt())
                } else {
                    val hexWithHash = if (hexColor.trim().startsWith("#")) hexColor.trim() else "#${hexColor.trim()}"
                    androidx.compose.ui.graphics.Color(AndroidColor.parseColor(hexWithHash))
                }
            } catch (e: Exception) {
                defaultColor
            }
        }
    }
}
