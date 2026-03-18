package com.receiptscan.di

import android.content.Context
import androidx.room.Room
import com.receiptscan.data.local.dao.LineItemDao
import com.receiptscan.data.local.dao.ReceiptDao
import com.receiptscan.data.local.dao.TagDao
import com.receiptscan.data.local.database.ReceiptDatabase
import com.receiptscan.data.remote.api.ClaudeApiService
import com.receiptscan.data.remote.api.QuickBooksApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class QuickBooksRetrofit

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideReceiptDatabase(@ApplicationContext context: Context): ReceiptDatabase {
        return Room.databaseBuilder(
            context,
            ReceiptDatabase::class.java,
            ReceiptDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideReceiptDao(database: ReceiptDatabase): ReceiptDao = database.receiptDao()

    @Provides
    @Singleton
    fun provideLineItemDao(database: ReceiptDatabase): LineItemDao = database.lineItemDao()

    @Provides
    @Singleton
    fun provideTagDao(database: ReceiptDatabase): TagDao = database.tagDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.anthropic.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideClaudeApiService(retrofit: Retrofit): ClaudeApiService {
        return retrofit.create(ClaudeApiService::class.java)
    }

    // ── QuickBooks ────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @QuickBooksRetrofit
    fun provideQuickBooksRetrofit(okHttpClient: OkHttpClient): Retrofit {
        // Base URL switches between sandbox and production at runtime via the
        // Authorization header; Retrofit only needs the common root.
        return Retrofit.Builder()
            .baseUrl("https://quickbooks.api.intuit.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideQuickBooksApiService(@QuickBooksRetrofit retrofit: Retrofit): QuickBooksApiService {
        return retrofit.create(QuickBooksApiService::class.java)
    }
}
