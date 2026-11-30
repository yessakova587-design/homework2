package com.example.gifapp.data

import kotlinx.serialization.Serializable

/** Одна картинка в нашем приложении (уже «чистая», без лишних полей API). */
@Serializable
data class GifItem(
    val id: String,
    val url: String,
    val width: Int,
    val height: Int
) {
    /** Отношение ширины к высоте — нужно, чтобы карточка сохраняла пропорции. */
    val aspectRatio: Float get() = width.toFloat() / height.toFloat()
}

/** Результат загрузки одной страницы. */
data class GifPage(
    val items: List<GifItem>,
    val nextOffset: Int,
    val hasMore: Boolean
)

/** То, что сохраняем на диск, чтобы показать данные без интернета. */
@Serializable
data class CachedGifs(
    val items: List<GifItem>,
    val nextOffset: Int
)
