package com.mermela.nearby.domain.model

object AppDefaultLocation {
    const val NAME = "Istanbul"
    const val LATITUDE = 41.015137
    const val LONGITUDE = 28.979530

    fun toLatLng(): LatLng = LatLng(
        latitude = LATITUDE,
        longitude = LONGITUDE
    )
}
