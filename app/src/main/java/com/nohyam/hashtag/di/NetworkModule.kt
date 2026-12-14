package com.nohyam.hashtag.di

import com.nohyam.hashtag.BuildConfig
import com.nohyam.hashtag.data.remote.TmdbApi
import com.nohyam.hashtag.data.remote.TmdbDetailApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

class MissingTmdbTokenException : IOException("TMDB 인증 설정이 필요합니다.")

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    // Shared with HTTP tests; never attach a logging interceptor to this client.
    internal fun createClient(token: String): OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            if (token.isBlank()) throw MissingTmdbTokenException()
            chain.proceed(chain.request().newBuilder()
                .header("Authorization", "Bearer $token").build())
        }.build()

    @Provides @Singleton
    fun provideClient(): OkHttpClient = createClient(BuildConfig.TMDB_READ_ACCESS_TOKEN)

    @Provides @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.themoviedb.org/3/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton
    fun provideApi(retrofit: Retrofit): TmdbApi = retrofit.create(TmdbApi::class.java)

    @Provides @Singleton
    fun provideDetailApi(retrofit: Retrofit): TmdbDetailApi = retrofit.create(TmdbDetailApi::class.java)
}
