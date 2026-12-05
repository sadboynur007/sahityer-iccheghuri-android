package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AppBanner
import kotlinx.coroutines.flow.Flow

@Dao
interface AppBannerDao {
    @Query("SELECT * FROM app_banners WHERE isActive = 1 ORDER BY date DESC")
    fun getActiveBanners(): Flow<List<AppBanner>>

    @Query("SELECT * FROM app_banners ORDER BY date DESC")
    fun getAllBanners(): Flow<List<AppBanner>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBanner(banner: AppBanner)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBanners(banners: List<AppBanner>)

    @Update
    suspend fun updateBanner(banner: AppBanner)

    @Query("DELETE FROM app_banners WHERE id = :id")
    suspend fun deleteBannerById(id: String)

    @Query("DELETE FROM app_banners WHERE id NOT IN (:validIds)")
    suspend fun deleteBannersNotIn(validIds: List<String>)

    @Query("DELETE FROM app_banners")
    suspend fun deleteAllBanners()
}

