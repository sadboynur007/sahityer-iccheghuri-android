package com.example.data.local

import androidx.room.*
import com.example.data.model.FeaturedLiterature
import kotlinx.coroutines.flow.Flow

@Dao
interface FeaturedLiteratureDao {
    @Query("SELECT * FROM featured_literature WHERE isActive = 1 ORDER BY displayOrder ASC")
    fun getActiveLiterature(): Flow<List<FeaturedLiterature>>

    @Query("SELECT * FROM featured_literature ORDER BY displayOrder ASC")
    fun getAllLiterature(): Flow<List<FeaturedLiterature>>

    @Query("SELECT * FROM featured_literature WHERE authorId = :authorId AND isActive = 1")
    fun getLiteratureByAuthor(authorId: String): Flow<List<FeaturedLiterature>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiterature(literature: FeaturedLiterature)

    @Update
    suspend fun updateLiterature(literature: FeaturedLiterature)

    @Delete
    suspend fun deleteLiterature(literature: FeaturedLiterature)
}
