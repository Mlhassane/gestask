package com.example.location

import android.location.Location

object LocationUtils {
    /**
     * Calculates the distance between two points in meters, with a safe Haversine fallback.
     */
    fun calculateDistance(startLat: Double, startLng: Double, endLat: Double, endLng: Double): Float {
        val results = FloatArray(1)
        return try {
            Location.distanceBetween(startLat, startLng, endLat, endLng, results)
            results[0]
        } catch (e: Exception) {
            // Safe mathematical fallback (Haversine)
            val earthRadius = 6371000.0 // meters
            val dLat = Math.toRadians(endLat - startLat)
            val dLng = Math.toRadians(endLng - startLng)
            val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                    Math.cos(Math.toRadians(startLat)) * Math.cos(Math.toRadians(endLat)) *
                    Math.sin(dLng / 2) * Math.sin(dLng / 2)
            val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
            (earthRadius * c).toFloat()
        }
    }

    /**
     * Format coordinates into a readable DMS or Decimal string.
     */
    fun formatCoordinates(lat: Double, lng: Double): String {
        return String.format("%.5f°, %.5f°", lat, lng)
    }
}
