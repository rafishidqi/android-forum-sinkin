package com.sidki.forumsinkin.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // Penting:
    // Untuk emulator Android, gunakan IP ini untuk mengakses localhost komputer Anda.
    // Jika menggunakan perangkat fisik, ganti dengan IP lokal komputer Anda (misal: "http://192.168.1.X/sinkin_api/")
    // Pastikan server web Anda (Apache/Nginx) berjalan dan melayani folder sinkin_api
    private const val BASE_URL = "http://192.168.1.13/api-sinkin/"
    // 192.168.1.97 wifi
    //  hospot hp
    // sinkin.shinki.my.id

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY // Level log: BASIC, HEADERS, BODY, NONE
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor) // Tambahkan interceptor untuk logging
        .connectTimeout(30, TimeUnit.SECONDS) // Waktu tunggu koneksi
        .readTimeout(30, TimeUnit.SECONDS)    // Waktu tunggu membaca data
        .writeTimeout(30, TimeUnit.SECONDS)   // Waktu tunggu menulis data
        .build()

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient) // Gunakan OkHttpClient dengan interceptor
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
