package com.mermela.nearby.di

import com.mermela.nearby.data.AssistantRepository
import com.mermela.nearby.data.AssistantRepositoryImpl
import com.mermela.nearby.data.AssistantSseClient
import com.mermela.nearby.data.AssistantSseClientImpl
import com.mermela.nearby.data.collections.AssistantCollectionsRepository
import com.mermela.nearby.data.collections.AssistantCollectionsRepositoryImpl
import com.mermela.nearby.data.discoveries.AssistantDiscoveryRepository
import com.mermela.nearby.data.discoveries.AssistantDiscoveryRepositoryImpl
import com.mermela.nearby.data.recommendation.RecommendationRepository
import com.mermela.nearby.data.recommendation.RecommendationRepositoryImpl
import com.mermela.nearby.data.repository.LocationDataRepositoryImpl
import com.mermela.nearby.data.repository.LocationRepositoryImpl
import com.mermela.nearby.data.repository.PlacesRepositoryImpl
import com.mermela.nearby.data.repository.RouteRepositoryImpl
import com.mermela.nearby.data.repository.SavedPlacesRepositoryImpl
import com.mermela.nearby.data.repository.SettingsRepositoryImpl
import com.mermela.nearby.domain.repository.LocationDataRepository
import com.mermela.nearby.domain.repository.LocationRepository
import com.mermela.nearby.domain.repository.PlacesRepository
import com.mermela.nearby.domain.repository.RouteRepository
import com.mermela.nearby.domain.repository.SavedPlacesRepository
import com.mermela.nearby.domain.repository.SettingsRepository
import com.mermela.nearby.domain.repository.AuthRepository
import com.mermela.nearby.data.repository.AuthRepositoryImpl
import com.mermela.nearby.domain.repository.ScoutRepository
import com.mermela.nearby.data.repository.ScoutRepositoryImpl
import com.mermela.nearby.domain.repository.MapsRepository
import com.mermela.nearby.data.repository.MapsRepositoryImpl
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRepositoryImpl
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepositoryImpl
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.AssistantTripRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for repository bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindPlacesRepository(
        placesRepositoryImpl: PlacesRepositoryImpl
    ): PlacesRepository
    
    @Binds
    @Singleton
    abstract fun bindSavedPlacesRepository(
        savedPlacesRepositoryImpl: SavedPlacesRepositoryImpl
    ): SavedPlacesRepository
    
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        settingsRepositoryImpl: SettingsRepositoryImpl
    ): SettingsRepository
    
    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        locationRepositoryImpl: LocationRepositoryImpl
    ): LocationRepository
    
    @Binds
    @Singleton
    abstract fun bindRouteRepository(
        routeRepositoryImpl: RouteRepositoryImpl
    ): RouteRepository
    
    @Binds
    @Singleton
    abstract fun bindDirectionsRepository(
        directionsRepositoryImpl: com.mermela.nearby.data.repository.DirectionsRepositoryImpl
    ): com.mermela.nearby.domain.repository.DirectionsRepository


    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSearchRepository(
        searchRepositoryImpl: com.mermela.nearby.data.repository.SearchRepositoryImpl
    ): com.mermela.nearby.domain.repository.SearchRepository

    @Binds
    @Singleton
    abstract fun bindLocationDataRepository(
        locationDataRepositoryImpl: LocationDataRepositoryImpl
    ): LocationDataRepository

    @Binds
    @Singleton
    abstract fun bindScoutRepository(
        scoutRepositoryImpl: ScoutRepositoryImpl
    ): ScoutRepository

    @Binds
    @Singleton
    abstract fun bindMapsRepository(
        mapsRepositoryImpl: MapsRepositoryImpl
    ): MapsRepository

    @Binds
    @Singleton
    abstract fun bindAssistantSseClient(
        impl: AssistantSseClientImpl
    ): AssistantSseClient

    @Binds
    @Singleton
    abstract fun bindAssistantRepository(
        impl: AssistantRepositoryImpl
    ): AssistantRepository

    @Binds
    @Singleton
    abstract fun bindAssistantCollectionsRepository(
        impl: AssistantCollectionsRepositoryImpl
    ): AssistantCollectionsRepository

    @Binds
    @Singleton
    abstract fun bindAssistantTripRepository(
        impl: AssistantTripRepositoryImpl
    ): AssistantTripRepository

    @Binds
    @Singleton
    abstract fun bindAssistantDiscoveryRepository(
        impl: AssistantDiscoveryRepositoryImpl
    ): AssistantDiscoveryRepository

    @Binds
    @Singleton
    abstract fun bindRecommendationRepository(
        impl: RecommendationRepositoryImpl
    ): RecommendationRepository

    @Binds
    @Singleton
    abstract fun bindRoamRepository(
        impl: RoamRepositoryImpl
    ): RoamRepository

    @Binds
    @Singleton
    abstract fun bindRoamRouteLocalRepository(
        impl: RoamRouteLocalRepositoryImpl
    ): RoamRouteLocalRepository
}

