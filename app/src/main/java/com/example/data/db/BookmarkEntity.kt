package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarked_searches")
data class BookmarkEntity(
    @PrimaryKey val url: String, // Treat URL as primary key to prevent duplicate bookmarks
    val title: String,
    val source: String,
    val hot: String?,
    val bookmarkedTime: Long = System.currentTimeMillis()
)
