package com.ecorecover.app.presentation.screens.orders

import com.google.android.gms.maps.model.LatLng
import kotlin.math.*

object RouteUtils {
    /**
     * Calculates the distance in kilometers between two LatLng points using the Haversine formula.
     */
    fun calculateDistance(start: LatLng, end: LatLng): Double {
        val latRes = Math.toRadians(end.latitude - start.latitude)
        val lngRes = Math.toRadians(end.longitude - start.longitude)
        
        val a = sin(latRes / 2).pow(2) + 
                cos(Math.toRadians(start.latitude)) * cos(Math.toRadians(end.latitude)) * 
                sin(lngRes / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return 6371 * c // Radius of the Earth in km
    }

    /**
     * Calculates the bearing (in degrees) from the start location to the end location.
     */
    fun calculateBearing(start: LatLng, end: LatLng): Float {
        val lat1 = Math.toRadians(start.latitude)
        val lat2 = Math.toRadians(end.latitude)
        val lng1 = Math.toRadians(start.longitude)
        val lng2 = Math.toRadians(end.longitude)

        val dLng = lng2 - lng1

        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val bearingRad = atan2(y, x)
        val bearingDeg = Math.toDegrees(bearingRad)
        return ((bearingDeg + 360) % 360).toFloat()
    }

    /**
     * Interpolates between start and end LatLng by fraction t (0.0 to 1.0).
     */
    fun interpolateLatLng(start: LatLng, end: LatLng, t: Float): LatLng {
        val lat = start.latitude + (end.latitude - start.latitude) * t
        val lng = start.longitude + (end.longitude - start.longitude) * t
        return LatLng(lat, lng)
    }

    /**
     * Data structure representing a point and direction on a route path.
     */
    data class PathSample(val position: LatLng, val bearing: Float)

    /**
     * Interpolates along a multi-point path at fraction t (0.0 to 1.0).
     */
    fun interpolatePath(path: List<LatLng>, t: Float): PathSample {
        if (path.isEmpty()) return PathSample(LatLng(0.0, 0.0), 0f)
        if (path.size == 1) return PathSample(path[0], 0f)
        if (t <= 0f) return PathSample(path[0], calculateBearing(path[0], path[1]))
        if (t >= 1f) return PathSample(path.last(), calculateBearing(path[path.size - 2], path.last()))

        val segmentDistances = DoubleArray(path.size - 1)
        var totalDist = 0.0
        for (i in 0 until path.size - 1) {
            segmentDistances[i] = calculateDistance(path[i], path[i + 1])
            totalDist += segmentDistances[i]
        }

        val targetDist = totalDist * t
        var accumulatedDist = 0.0
        for (i in 0 until path.size - 1) {
            val nextAccumulated = accumulatedDist + segmentDistances[i]
            if (targetDist <= nextAccumulated) {
                val segT = ((targetDist - accumulatedDist) / segmentDistances[i]).toFloat().coerceIn(0f, 1f)
                val pos = interpolateLatLng(path[i], path[i + 1], segT)
                val bearing = calculateBearing(path[i], path[i + 1])
                return PathSample(pos, bearing)
            }
            accumulatedDist = nextAccumulated
        }
        return PathSample(path.last(), calculateBearing(path[path.size - 2], path.last()))
    }
}
