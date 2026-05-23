package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HotSearchResponse(
    @Json(name = "success") val success: Boolean,
    @Json(name = "title") val title: String?,
    @Json(name = "subtitle") val subtitle: String?,
    @Json(name = "update_time") val updateTime: String?,
    @Json(name = "data") val data: List<HotSearchItem>?
)
