package com.mermela.nearby.ui.screens.roam

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wc
import androidx.compose.ui.graphics.vector.ImageVector
import com.mermela.nearby.domain.model.PlaceCategory

internal val PlaceCategory.markerIcon: ImageVector
    get() = when (this) {
        PlaceCategory.RECOMMENDED -> Icons.Filled.Star
        PlaceCategory.HOTEL -> Icons.Filled.Hotel
        PlaceCategory.CAMPING -> Icons.Filled.Forest
        PlaceCategory.GAS_STATION -> Icons.Filled.LocalGasStation
        PlaceCategory.AUTO_SERVICE -> Icons.Filled.CarRepair
        PlaceCategory.PHARMACY -> Icons.Filled.LocalPharmacy
        PlaceCategory.ATM -> Icons.Filled.LocalAtm
        PlaceCategory.BANK -> Icons.Filled.AccountBalance
        PlaceCategory.HOSPITAL -> Icons.Filled.LocalHospital
        PlaceCategory.MARKET -> Icons.Filled.LocalGroceryStore
        PlaceCategory.PARKING -> Icons.Filled.LocalParking
        PlaceCategory.RESTROOM -> Icons.Filled.Wc
        PlaceCategory.MUSEUM -> Icons.Filled.Museum
        PlaceCategory.ART_GALLERY -> Icons.Filled.Palette
        PlaceCategory.LIBRARY -> Icons.Filled.LocalLibrary
        PlaceCategory.BOOK_STORE -> Icons.Filled.MenuBook
        PlaceCategory.RELIGIOUS_PLACES -> Icons.Filled.Church
        PlaceCategory.RESTAURANT -> Icons.Filled.Restaurant
        PlaceCategory.SHOPPING -> Icons.Filled.ShoppingBag
        PlaceCategory.BEAUTY_HAIR -> Icons.Filled.ContentCut
        PlaceCategory.SPA -> Icons.Filled.Spa
        PlaceCategory.COFFEE -> Icons.Filled.LocalCafe
        PlaceCategory.BAKERY -> Icons.Filled.BakeryDining
        PlaceCategory.ATTRACTION -> Icons.Filled.Attractions
        PlaceCategory.BEACH -> Icons.Filled.BeachAccess
        PlaceCategory.PARK -> Icons.Filled.Park
        PlaceCategory.DOG_PARK -> Icons.Filled.Pets
        PlaceCategory.NIGHTLIFE -> Icons.Filled.LocalBar
        PlaceCategory.CINEMA -> Icons.Filled.LocalMovies
        PlaceCategory.GYM -> Icons.Filled.FitnessCenter
    }
