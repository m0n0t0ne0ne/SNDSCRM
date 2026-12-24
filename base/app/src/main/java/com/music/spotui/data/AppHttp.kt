package com.music.spotui.data

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** The app's own plain HTTP client (covers of downloads), held back by the data saver. */
internal object AppHttp {
    val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(DataSaver.interceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}
