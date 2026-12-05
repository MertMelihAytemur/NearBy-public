package com.mermela.nearby.data.cache

import android.content.Context
import com.mermela.nearby.domain.usecase.GetPlaceDetailsUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaceDetailPrefetcher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getPlaceDetails: GetPlaceDetailsUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requested = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    fun prefetch(placeIds: List<String>, max: Int = 8) {
        placeIds.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .filter { requested.add(it) }
            .take(max)
            .forEach { id ->
                scope.launch {
                    getPlaceDetails(id).onSuccess { place ->
                        ImagePrefetcher.prefetch(context, place.photoUrls.take(1))
                    }
                }
            }
    }
}
