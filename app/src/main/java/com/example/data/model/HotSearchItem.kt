package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HotSearchItem(
    @Json(name = "index") val index: Int,
    @Json(name = "title") val title: String,
    @Json(name = "hot") val hot: String?,
    @Json(name = "url") val url: String
)
