package com.mermela.nearby.data.cache

import android.content.Context
import coil.imageLoader
import coil.request.ImageRequest

object ImagePrefetcher {

    private const val MAX_URLS = 24

    fun prefetch(context: Context, urls: List<String>) {
        if (urls.isEmpty()) return
        val app = context.applicationContext
        val loader = app.imageLoader
        urls.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_URLS)
            .forEach { url ->
                loader.enqueue(
                    ImageRequest.Builder(app)
                        .data(url)
                        .build()
                )
            }
    }
}
