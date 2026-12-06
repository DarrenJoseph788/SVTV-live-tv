package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Url

interface FamelackClient {

    @GET("channels/raw/countries/{code}.json")
    suspend fun getCountryChannels(@Path("code") lowerCode: String): ResponseBody

    @GET
    suspend fun getCountryChannelsByUrl(@Url url: String): ResponseBody

    companion object {
        fun primaryChannelsUrl(lowerCode: String): String =
            "https://raw.githubusercontent.com/famelack/famelack-channels/main/channels/raw/countries/$lowerCode.json"

        fun famelackDataRawUrl(lowerCode: String): String =
            "https://raw.githubusercontent.com/famelack/famelack-data/main/tv/raw/countries/$lowerCode.json"

        fun famelackDataTvUrl(lowerCode: String): String =
            "https://raw.githubusercontent.com/famelack/famelack-data/main/tv/countries/$lowerCode.json"
    }
}
