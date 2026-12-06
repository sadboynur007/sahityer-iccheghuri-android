package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "writings")
data class Writing(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val content: String,
    val authorName: String,
    val authorEmail: String = "",
    val authorPhone: String = "",
    val authorLocation: String = "",
    val authorBio: String = "",
    val authorPhotoUrl: String = "",
    val coverPhotoUrl: String = "",
    val status: String = STATUS_PENDING, // "pending", "approved", "rejected", "correction_required"
    val submitDate: Long = System.currentTimeMillis(),
    val approvalDate: Long? = null,
    val reviewNotes: String = "",
    val views: Int = 0,
    val likes: Int = 0,
    val isFeatured: Boolean = false,
    val isTrending: Boolean = false,
    val isBookmarked: Boolean = false,
    val isOfflineSaved: Boolean = false,
    val transactionId: String = "",
    val paymentScreenshotUrl: String = "",
    val paymentAmount: Double = 0.0,
    val authorId: String = "",
    val commentCount: Int = 0
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_CORRECTION = "correction_required"

        val CATEGORIES = LiteratureCategories.SUBMISSION_CATEGORIES
        val ALL_CATEGORIES = LiteratureCategories.PREDEFINED_CATEGORIES
    }
}
