package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Writing
import kotlinx.coroutines.flow.Flow

@Dao
interface WritingDao {
    @Query("SELECT * FROM writings WHERE status = 'approved' ORDER BY submitDate DESC")
    fun getAllApprovedWritings(): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE status = 'approved' AND category = :category ORDER BY submitDate DESC")
    fun getWritingsByCategory(category: String): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE id = :id")
    fun getWritingById(id: String): Flow<Writing?>

    @Query("SELECT * FROM writings WHERE id = :id")
    suspend fun getWritingByIdDirect(id: String): Writing?

    @Query("SELECT * FROM writings WHERE status = 'approved' AND (title LIKE '%' || :query || '%' OR authorName LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%') ORDER BY submitDate DESC")
    fun searchWritings(query: String): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE isBookmarked = 1 OR isOfflineSaved = 1 ORDER BY submitDate DESC")
    fun getSavedWritings(): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE status = :status ORDER BY submitDate DESC")
    fun getWritingsByStatus(status: String): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE authorEmail = :email ORDER BY submitDate DESC")
    fun getWritingsByAuthorEmail(email: String): Flow<List<Writing>>

    @Query("SELECT * FROM writings WHERE status = 'approved' AND ((authorId != '' AND authorId = :userId) OR (authorId = '' AND authorEmail != '' AND authorEmail = :email COLLATE NOCASE)) ORDER BY submitDate DESC")
    fun getPublishedWritingsByAuthor(userId: String, email: String): Flow<List<Writing>>

    @Query("SELECT COUNT(*) FROM writings WHERE status = 'approved' AND ((authorId != '' AND authorId = :userId) OR (authorId = '' AND authorEmail != '' AND authorEmail = :email COLLATE NOCASE))")
    fun getPublishedWritingsCountByAuthor(userId: String, email: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM writings WHERE status = :status")
    fun getCountByStatus(status: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM writings")
    fun getTotalCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWriting(writing: Writing)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWritings(writings: List<Writing>)

    @Update
    suspend fun updateWriting(writing: Writing)

    @Query("UPDATE writings SET authorPhotoUrl = :photoUrl WHERE ((authorId != '' AND authorId = :userId) OR (authorEmail != '' AND authorEmail = :email COLLATE NOCASE))")
    suspend fun updateAuthorPhotoForUser(userId: String, email: String, photoUrl: String)

    @Query("UPDATE writings SET likes = :count WHERE id = :writingId")
    suspend fun updateLikeCount(writingId: String, count: Int)

    @Query("UPDATE writings SET commentCount = :count WHERE id = :writingId")
    suspend fun updateCommentCount(writingId: String, count: Int)

    @Query("SELECT * FROM writings WHERE ((authorId != '' AND authorId = :userId) OR (authorEmail != '' AND authorEmail = :email COLLATE NOCASE))")
    suspend fun getWritingsByAuthorDirect(userId: String, email: String): List<Writing>

    @Query("DELETE FROM writings WHERE id = :id")
    suspend fun deleteWritingById(id: String)

    @Query("DELETE FROM writings WHERE status != 'approved'")
    suspend fun clearNonApprovedWritings()

    @Query("UPDATE writings SET isBookmarked = 0")
    suspend fun clearAllBookmarks()
}
