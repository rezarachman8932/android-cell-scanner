package com.app.pillar.data.api

import com.app.pillar.domain.repository.ConfigRepository
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory
import retrofit2.converter.moshi.MoshiConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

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

//    fun getOKHttp(configRepository: ConfigRepository) : OkHttpClient = OkHttpClient.Builder()
//        .addInterceptor(getInterceptorChain(configRepository))
//        .addInterceptor(getHTTPLoggingInterceptor())
//        .connectTimeout(30, TimeUnit.SECONDS)
//        .writeTimeout(30, TimeUnit.SECONDS)
//        .retryOnConnectionFailure(true)
//        .build()

    // ========== CHANGED PART HERE ==========
    fun getOKHttp(configRepository: ConfigRepository): OkHttpClient {
        val trustAllCerts = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(
                    chain: Array<out X509Certificate>?,
                    authType: String?
                ) { }

                override fun checkServerTrusted(
                    chain: Array<out X509Certificate>?,
                    authType: String?
                ) { }

                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            }
        )

        val sslContext = SSLContext.getInstance("SSL").apply {
            init(null, trustAllCerts, SecureRandom())
        }

        val sslSocketFactory = sslContext.socketFactory
        val trustManager = trustAllCerts[0] as X509TrustManager

        return OkHttpClient.Builder()
            // unsafe SSL
            .sslSocketFactory(sslSocketFactory, trustManager)
            .hostnameVerifier { _, _ -> true }

            .addInterceptor(getInterceptorChain(configRepository))
            .addInterceptor(getHTTPLoggingInterceptor())

            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    // ======================================

    private fun getHTTPLoggingInterceptor() : HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private fun getInterceptorChain(configRepository: ConfigRepository): Interceptor {
        return Interceptor { chain: Interceptor.Chain ->
            val original = chain.request()
            val builder = original.newBuilder()
                .method(original.method, original.body)
                .header("accept", "application/json")
                .header("Content-Type", "application/json")
                .cacheControl(CacheControl.Builder().noCache().build())
            configRepository.getToken()?.takeIf { it.isNotBlank() }?.let { token ->
                builder.header("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }
    }

}