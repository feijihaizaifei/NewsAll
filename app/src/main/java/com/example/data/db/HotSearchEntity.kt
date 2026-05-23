package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_hot_searches")
data class HotSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val source: String,       // e.g., "wbHot", "zhihuHot"
    val rankIndex: Int,       // Rank index e.g. 1, 2, 3
    val title: String,
    val hot: String?,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)
