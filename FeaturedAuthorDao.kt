package com.example.data.local

import androidx.room.*
import com.example.data.model.FeaturedAuthor
import kotlinx.coroutines.flow.Flow

@Dao
interface FeaturedAuthorDao {
    @Query("SELECT * FROM featured_authors WHERE isActive = 1 ORDER BY displayOrder ASC")
    fun getActiveAuthors(): Flow<List<FeaturedAuthor>>

    @Query("SELECT * FROM featured_authors ORDER BY displayOrder ASC")
    fun getAllAuthors(): Flow<List<FeaturedAuthor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthor(author: FeaturedAuthor)

    @Update
    suspend fun updateAuthor(author: FeaturedAuthor)

    @Delete
    suspend fun deleteAuthor(author: FeaturedAuthor)
}
