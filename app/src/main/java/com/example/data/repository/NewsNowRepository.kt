package com.example.data.repository

import com.example.data.api.NewsNowApi
import com.example.data.db.BookmarkEntity
import com.example.data.db.HotSearchEntity
import com.example.data.db.NewsNowDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NewsNowRepository(
    private val api: NewsNowApi,
    private val dao: NewsNowDao
) {
    // Flows observed by ViewModel
    fun getCachedHotSearches(source: String): Flow<List<HotSearchEntity>> {
        return dao.getCachedSearches(source)
    }

    val bookmarkedFeeds: Flow<List<BookmarkEntity>> = dao.getAllBookmarks()

    // Refreshing network cache
    suspend fun refreshHotSearches(source: String) {
        val response = api.getHotSearchList(source)
        if (response.success && response.data != null) {
            val entities = response.data.map { item ->
                HotSearchEntity(
                    source = source,
                    rankIndex = item.index,
                    title = item.title,
                    hot = item.hot ?: "",
                    url = item.url
                )
            }
            dao.refreshCache(source, entities)
        } else {
            throw Exception("Failed to load hot search data from NewsNow API")
        }
    }

    // Bookmark actions
    suspend fun toggleBookmark(title: String, url: String, source: String, hot: String?) {
        val isFav = dao.isBookmarked(url)
        if (isFav) {
            dao.deleteBookmark(url)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    url = url,
                    title = title,
                    source = source,
                    hot = hot ?: ""
                )
            )
        }
    }

    fun isBookmarked(url: String): Flow<Boolean> {
        return dao.isBookmarkedFlow(url)
    }
}
