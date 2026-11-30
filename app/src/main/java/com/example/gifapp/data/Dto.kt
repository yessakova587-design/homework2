package com.example.gifapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * DTO — классы, которые один в один повторяют JSON от Giphy.
 * Ответ выглядит примерно так:
 * { "data": [ { "id": "abc", "images": { "downsized": { "url": "...", "width": "300", "height": "200" } } } ],
 *   "pagination": { "total_count": 500, "count": 20, "offset": 0 } }
 * Ширина и высота приходят строками, поэтому дальше конвертируем их в числа.
 */
@Serializable
data class GiphyResponse(
    val data: List<GifDto> = emptyList(),
    val pagination: PaginationDto? = null
)

@Serializable
data class GifDto(
    val id: String,
    val images: ImagesDto? = null
)

@Serializable
data class ImagesDto(
    val downsized: ImageDto? = null
)

@Serializable
data class ImageDto(
    val url: String? = null,
    val width: String? = null,
    val height: String? = null
)

@Serializable
data class PaginationDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val count: Int = 0,
    val offset: Int = 0
)
