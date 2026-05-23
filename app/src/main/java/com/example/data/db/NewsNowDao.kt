package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsNowDao {

    // --- Caching Operations ---
    @Query("SELECT * FROM cached_hot_searches WHERE source = :source ORDER BY rankIndex ASC")
    fun getCachedSearches(source: String): Flow<List<HotSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(searches: List<HotSearchEntity>)

    @Query("DELETE FROM cached_hot_searches WHERE source = :source")
    suspend fun deleteBySource(source: String)

    @Transaction
    suspend fun refreshCache(source: String, searches: List<HotSearchEntity>) {
        deleteBySource(source)
        insertAll(searches)
    }

    // --- Bookmarking Operations ---
    @Query("SELECT * FROM bookmarked_searches ORDER BY bookmarkedTime DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarked_searches WHERE url = :url")
    suspend fun deleteBookmark(url: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarked_searches WHERE url = :url LIMIT 1)")
    fun isBookmarkedFlow(url: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarked_searches WHERE url = :url LIMIT 1)")
    suspend fun isBookmarked(url: String): Boolean
}
