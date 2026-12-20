package com.omfgtv.docs

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.omfgtv.docs.data.api.BaseUrlInterceptor
import com.omfgtv.docs.data.api.CsrfInterceptor
import com.omfgtv.docs.data.api.DocsApi
import com.omfgtv.docs.data.api.PersistentCookieJar
import com.omfgtv.docs.data.api.ServerSettings
import com.omfgtv.docs.data.cache.FileStore
import com.omfgtv.docs.data.db.AppDatabase
import com.omfgtv.docs.BuildConfig
import com.omfgtv.docs.data.repo.AuthRepository
import com.omfgtv.docs.data.repo.DocumentRepository
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class DocsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    private val gson = Gson()
    val serverSettings = ServerSettings(context)
    private val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "docs-session",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
    val cookieJar = PersistentCookieJar(prefs)
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .addInterceptor(BaseUrlInterceptor { serverSettings.httpUrl() })
        .addInterceptor(CsrfInterceptor(cookieJar))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            },
        )
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val api = Retrofit.Builder()
        .baseUrl("http://docs.invalid/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(DocsApi::class.java)
    private val database = Room.databaseBuilder(context, AppDatabase::class.java, "docs.db").build()
    val fileStore = FileStore(context)
    val authRepository = AuthRepository(api, cookieJar, database.documentDao(), fileStore, gson)
    val documentRepository = DocumentRepository(api, database.documentDao(), fileStore, gson, context)
}
