package com.ecorecover.app.presentation.screens.orders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.sin

class RouteAnimator(
    private val path: List<LatLng>,
    private val durationMs: Int = 22000
) {
    private val start = path.firstOrNull() ?: LatLng(0.0, 0.0)
    private val destination = path.lastOrNull() ?: LatLng(0.0, 0.0)
    private val totalDistance = calculatePathDistance(path)

    private val _trackingState = MutableStateFlow(
        TrackingState(
            recyclerPosition = start,
            rotation = if (path.size > 1) RouteUtils.calculateBearing(path[0], path[1]) else 0f,
            etaMinutes = (totalDistance * 3.5).toInt().coerceAtLeast(1),
            distanceRemainingKm = totalDistance,
            status = TrackingStatus.ASSIGNED,
            progress = 0f
        )
    )
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private fun calculatePathDistance(points: List<LatLng>): Double {
        var dist = 0.0
        for (i in 0 until points.size - 1) {
            dist += RouteUtils.calculateDistance(points[i], points[i + 1])
        }
        return dist
    }

    suspend fun startSimulation() {
        val animatable = Animatable(0f)
        val initialEta = (totalDistance * 3.5).toInt().coerceAtLeast(1)

        animatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = durationMs,
                easing = LinearEasing
            )
        ) {
            val progress = value
            
            // Introduce a subtle speed curve (slowing down midway at intersections, speeding up on straights)
            val adjustedProgress = if (progress < 1f) {
                val wave = (sin(progress * Math.PI * 2.0) * 0.04).toFloat()
                (progress + wave).coerceIn(0f, 0.99f)
            } else {
                1f
            }

            val sample = RouteUtils.interpolatePath(path, adjustedProgress)
            val currentDistance = maxOf(0.0, totalDistance * (1f - adjustedProgress))
            val currentEta = maxOf(0, (initialEta * (1f - adjustedProgress)).toInt())

            val currentStatus = when {
                adjustedProgress >= 1f -> TrackingStatus.COMPLETE
                adjustedProgress >= 0.9f -> TrackingStatus.ARRIVED
                adjustedProgress >= 0.7f -> TrackingStatus.ARRIVING
                adjustedProgress >= 0.25f -> TrackingStatus.EN_ROUTE
                else -> TrackingStatus.ASSIGNED
            }

            _trackingState.update {
                it.copy(
                    recyclerPosition = sample.position,
                    rotation = sample.bearing,
                    etaMinutes = currentEta,
                    distanceRemainingKm = currentDistance,
                    status = currentStatus,
                    isPaymentReleased = adjustedProgress >= 1f,
                    progress = adjustedProgress
                )
            }
        }
    }
}
