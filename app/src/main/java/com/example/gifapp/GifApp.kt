package com.example.gifapp

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.gifapp.data.GifRepository
import com.example.gifapp.data.GiphyApi
import com.example.gifapp.notification.GifNotifier
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import java.io.File

/**
 * Класс Application создаётся один раз при запуске процесса приложения.
 * Здесь мы вручную собираем «зависимости» (сеть, репозиторий, загрузчик картинок),
 * чтобы потом отдавать их во ViewModel.
 */
class GifApp : Application(), ImageLoaderFactory {

    lateinit var repository: GifRepository
        private set

    override fun onCreate() {
        super.onCreate()

        val json = Json {
            ignoreUnknownKeys = true // игнорировать поля, которых нет в наших классах
            coerceInputValues = true
        }

        val retrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.GIPHY_BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        repository = GifRepository(
            api = retrofit.create(GiphyApi::class.java),
            apiKey = BuildConfig.GIPHY_API_KEY,
            cacheFile = File(cacheDir, DATA_CACHE_FILE),
            json = json
        )

        GifNotifier.createChannel(this)
    }

    /**
     * Coil (библиотека картинок) сам вызовет этот метод и использует наш загрузчик.
     * Здесь включаем поддержку GIF и кеш изображений в памяти и на диске.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(MEMORY_CACHE_PERCENT)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(cacheDir, IMAGE_CACHE_DIR))
                .maxSizeBytes(IMAGE_CACHE_BYTES)
                .build()
        }
        .respectCacheHeaders(false) // кешируем всегда, не завися от заголовков сервера
        .build()

    private companion object {
        const val DATA_CACHE_FILE = "gifs_cache.json"
        const val IMAGE_CACHE_DIR = "image_cache"
        const val MEMORY_CACHE_PERCENT = 0.25
        const val IMAGE_CACHE_BYTES = 150L * 1024 * 1024
    }
}
