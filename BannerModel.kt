package com.example.data.model

data class BannerModel(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val imageBase64: String = "",
    val linkUrl: String = "",
    val routeName: String = "",
    val buttonText: String = "",
    val isActive: Boolean = true,
    val order: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Checks whether this banner has a valid displayable image (either non-blank Base64 or valid HTTP/HTTPS URL).
     */
    fun hasValidImage(): Boolean {
        if (imageBase64.isNotBlank()) return true
        val trimmedUrl = imageUrl.trim()
        return trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
    }

    /**
     * Checks whether this banner has a clickable action (either internal routeName or external linkUrl).
     */
    fun hasTapAction(): Boolean {
        return routeName.isNotBlank() || isValidExternalUrl(linkUrl)
    }

    /**
     * Checks whether this banner has title or detailed description content to show in the Details Dialog.
     */
    fun hasDetailsContent(): Boolean {
        return title.isNotBlank() || subtitle.isNotBlank()
    }

    /**
     * Checks whether this banner has any text or CTA button content to display below the 16:9 image.
     */
    fun hasTextContent(): Boolean {
        return title.isNotBlank() || subtitle.isNotBlank() || buttonText.isNotBlank()
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "title" to title.trim(),
            "subtitle" to subtitle.trim(),
            "imageUrl" to imageUrl.trim(),
            "imageBase64" to imageBase64.trim(),
            "linkUrl" to linkUrl.trim(),
            "routeName" to routeName.trim(),
            "buttonText" to buttonText.trim(),
            "isActive" to isActive,
            "order" to order,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        fun isValidExternalUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val trimmed = url.trim()
            return trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
        }

        fun fromMap(id: String, map: Map<String, Any?>?): BannerModel {
            if (map == null) return BannerModel(id = id)

            val rawCreatedAt = map["createdAt"]
            val parsedCreatedAt = when (rawCreatedAt) {
                is Number -> rawCreatedAt.toLong()
                is com.google.firebase.Timestamp -> rawCreatedAt.toDate().time
                is String -> rawCreatedAt.toLongOrNull() ?: System.currentTimeMillis()
                else -> System.currentTimeMillis()
            }

            val rawUpdatedAt = map["updatedAt"]
            val parsedUpdatedAt = when (rawUpdatedAt) {
                is Number -> rawUpdatedAt.toLong()
                is com.google.firebase.Timestamp -> rawUpdatedAt.toDate().time
                is String -> rawUpdatedAt.toLongOrNull() ?: parsedCreatedAt
                else -> parsedCreatedAt
            }

            val rawOrder = map["order"]
            val parsedOrder = when (rawOrder) {
                is Number -> rawOrder.toInt()
                is String -> rawOrder.toIntOrNull() ?: 1
                else -> 1
            }

            val rawIsActive = map["isActive"]
            val parsedIsActive = when (rawIsActive) {
                is Boolean -> rawIsActive
                is String -> rawIsActive.equals("true", ignoreCase = true)
                is Number -> rawIsActive.toInt() != 0
                else -> true
            }

            val parsedSubtitle = (map["subtitle"] as? String)?.trim().orEmpty().ifBlank {
                (map["description"] as? String)?.trim().orEmpty()
            }

            return BannerModel(
                id = id.ifBlank { (map["id"] as? String).orEmpty() },
                title = (map["title"] as? String)?.trim().orEmpty(),
                subtitle = parsedSubtitle,
                imageUrl = (map["imageUrl"] as? String)?.trim().orEmpty(),
                imageBase64 = (map["imageBase64"] as? String)?.trim().orEmpty(),
                linkUrl = (map["linkUrl"] as? String)?.trim().orEmpty(),
                routeName = (map["routeName"] as? String)?.trim().orEmpty(),
                buttonText = (map["buttonText"] as? String)?.trim().orEmpty(),
                isActive = parsedIsActive,
                order = parsedOrder,
                createdAt = parsedCreatedAt,
                updatedAt = parsedUpdatedAt
            )
        }

        /**
         * Filters active banners with valid image data and sorts them by order ascending, then createdAt descending.
         */
        fun filterAndSortActiveBanners(banners: List<BannerModel>): List<BannerModel> {
            return banners
                .filter { it.isActive && it.hasValidImage() }
                .sortedWith(
                    compareBy<BannerModel> { it.order }
                        .thenByDescending { it.createdAt }
                )
        }

        /**
         * Sorts all banners for Admin Panel view by order ascending, then createdAt descending.
         */
        fun sortAllBannersForAdmin(banners: List<BannerModel>): List<BannerModel> {
            return banners.sortedWith(
                compareBy<BannerModel> { it.order }
                    .thenByDescending { it.createdAt }
            )
        }
    }
}
