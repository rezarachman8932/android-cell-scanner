package com.app.pillar.data.api

import com.app.pillar.domain.repository.ConfigRepository
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object APIService {

    const val BASE_URL = "https://18.142.132.141/api/"

    inline fun <reified I> create(configRepository: ConfigRepository) : I {
        return builder(BASE_URL, configRepository)
    }

    inline fun <reified I> builder(url: String, configRepository: ConfigRepository) : I {
        val retrofit = Retrofit.Builder()
            .baseUrl(url)
            .client(getOKHttp(configRepository))
            .addConverterFactory(MoshiConverterFactory.create())
            .addCallAdapterFactory(RxJava2CallAdapterFactory.create())
            .build()
        return retrofit.create(I::class.java)
    }

    fun getOKHttp(configRepository: ConfigRepository) : OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(getInterceptorChain(configRepository))
        .addInterceptor(getHTTPLoggingInterceptor())
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun getHTTPLoggingInterceptor() : HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private fun getInterceptorChain(configRepository: ConfigRepository): Interceptor {
        return Interceptor { chain: Interceptor.Chain ->
            val request: Request = chain.request().newBuilder()
                .header("accept", "application/json")
                .header("Content-Type", "application/json")
                .header("X-CSRFTOKEN", configRepository.getToken()!!)
                .cacheControl(CacheControl.Builder().noCache().build())
                .build()
            chain.proceed(request)
        }
    }

}