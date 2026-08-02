package com.ecorecover.app.presentation.screens.orders

import com.google.android.gms.maps.model.LatLng

enum class TrackingStatus(val displayName: String) {
    ASSIGNED("Recycler Assigned"),
    EN_ROUTE("En Route"),
    ARRIVING("Arriving"),
    ARRIVED("Arrived"),
    COMPLETE("Pickup Complete")
}

data class TrackingState(
    val recyclerPosition: LatLng,
    val rotation: Float = 0f,
    val etaMinutes: Int = 0,
    val distanceRemainingKm: Double = 0.0,
    val status: TrackingStatus = TrackingStatus.ASSIGNED,
    val isPaymentReleased: Boolean = false,
    val progress: Float = 0f
)
