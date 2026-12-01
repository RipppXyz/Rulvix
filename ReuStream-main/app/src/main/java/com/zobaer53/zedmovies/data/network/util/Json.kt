

package com.zobaer53.zedmovies.data.network.util

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
internal val defaultJson = Json {
    ignoreUnknownKeys = true
    // TMDB sometimes sends null / omits fields the docs call required (e.g. a next episode with
    // no air date); fall back to the model's defaults instead of failing the whole details call.
    coerceInputValues = true
    explicitNulls = false
}
