package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CountryDto(
    val name: String,
    val code: String,
    val languages: List<String>? = null,
    val flag: String? = null
)
