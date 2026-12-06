package com.example.data.remote

import com.example.data.model.CountryDto
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path

interface IptvApiService {

    @GET("api/countries.json")
    suspend fun getCountries(): List<CountryDto>

    @GET("iptv/countries/{code}.m3u")
    suspend fun getCountryPlaylist(@Path("code") lowerCode: String): ResponseBody
}
