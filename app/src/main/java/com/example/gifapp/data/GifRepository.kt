package com.example.gifapp.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Репозиторий — единственное место, которое знает, ОТКУДА берутся данные:
 * из сети или из файлового кеша. ViewModel про это ничего не знает.
 */
class GifRepository(
    private val api: GiphyApi,
    private val apiKey: String,
    private val cacheFile: File,
    private val json: Json
) {

    /** Загружает страницу из сети. Вместо исключений возвращает Result. */
    suspend fun fetchPage(offset: Int): Result<GifPage> = try {
        val response = api.trending(apiKey = apiKey, limit = PAGE_SIZE, offset = offset)
        val items = response.data.mapNotNull { it.toGifItem() }
        val nextOffset = offset + response.data.size
        val total = response.pagination?.totalCount ?: nextOffset
        Result.success(
            GifPage(
                items = items,
                nextOffset = nextOffset,
                hasMore = response.data.isNotEmpty() && nextOffset < total
            )
        )
    } catch (e: CancellationException) {
        throw e // отмену корутины нельзя «глотать»
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Сохраняет всё, что загружено, в файл (кеш данных). */
    suspend fun saveCache(data: CachedGifs) = withContext(Dispatchers.IO) {
        try {
            cacheFile.writeText(json.encodeToString(data))
        } catch (e: IOException) {
            // Кеш — это бонус: если не получилось записать, приложение работает дальше
        }
    }

    /** Читает кеш с диска. Если файла нет или он повреждён — вернёт null. */
    suspend fun loadCache(): CachedGifs? = withContext(Dispatchers.IO) {
        try {
            if (cacheFile.exists()) json.decodeFromString<CachedGifs>(cacheFile.readText()) else null
        } catch (e: IOException) {
            null
        } catch (e: SerializationException) {
            null
        }
    }

    /** Превращаем «сырой» ответ API в наш чистый GifItem. Битые записи отбрасываем. */
    private fun GifDto.toGifItem(): GifItem? {
        val image = images?.downsized ?: return null
        val url = image.url ?: return null
        val width = image.width?.toIntOrNull() ?: return null
        val height = image.height?.toIntOrNull() ?: return null
        if (width <= 0 || height <= 0) return null
        return GifItem(id = id, url = url, width = width, height = height)
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
