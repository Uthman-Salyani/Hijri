package com.example.hijricalendar.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toInstant
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure offline astronomical sunset (Maghrib) calculator using standard NOAA/Meeus solar position
 * equations with official zenith angle 90.833 degrees (accounting for solar radius + atmospheric refraction).
 */
object SunsetCalculator {

    data class CityPreset(
        val name: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
    )

    val presetCities: List<CityPreset> = listOf(
        CityPreset("Makkah", "Saudi Arabia", 21.4225, 39.8262),
        CityPreset("Madinah", "Saudi Arabia", 24.4672, 39.6111),
        CityPreset("Riyadh", "Saudi Arabia", 24.7136, 46.6753),
        CityPreset("Cairo", "Egypt", 30.0444, 31.2357),
        CityPreset("Istanbul", "Turkey", 41.0082, 28.9784),
        CityPreset("Dubai", "UAE", 25.2048, 55.2708),
        CityPreset("Doha", "Qatar", 25.2854, 51.5310),
        CityPreset("Amman", "Jordan", 31.9454, 35.9284),
        CityPreset("Jerusalem", "Palestine", 31.7683, 35.2137),
        CityPreset("London", "UK", 51.5072, -0.1276),
        CityPreset("Paris", "France", 48.8566, 2.3522),
        CityPreset("Berlin", "Germany", 52.5200, 13.4050),
        CityPreset("New York", "USA", 40.7128, -74.0060),
        CityPreset("Chicago", "USA", 41.8781, -87.6298),
        CityPreset("Los Angeles", "USA", 34.0522, -118.2437),
        CityPreset("Toronto", "Canada", 43.6532, -79.3832),
        CityPreset("Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
        CityPreset("Jakarta", "Indonesia", -6.2088, 106.8456),
        CityPreset("Singapore", "Singapore", 1.3521, 103.8198),
        CityPreset("Karachi", "Pakistan", 24.8607, 67.0011),
        CityPreset("Lahore", "Pakistan", 31.5204, 74.3587),
        CityPreset("Dhaka", "Bangladesh", 23.8103, 90.4125),
        CityPreset("New Delhi", "India", 28.6139, 77.2090),
        CityPreset("Lagos", "Nigeria", 6.5244, 3.3792),
        CityPreset("Casablanca", "Morocco", 33.5731, -7.5898),
        CityPreset("Cape Town", "South Africa", -33.9249, 18.4241),
        CityPreset("Sydney", "Australia", -33.8688, 151.2093),
        CityPreset("Tokyo", "Japan", 35.6762, 139.6503),
    )

    /**
     * Calculates local sunset time `(hour24, minute)` for [date] at ([latitude], [longitude])
     * in [timeZone]. Returns `null` if the sun does not set on that date (polar day/night).
     */
    fun calculateSunset(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Pair<Int, Int>? {
        val dayOfYear = date.dayOfYear
        val noonInstant = LocalDateTime(date, LocalTime(12, 0)).toInstant(timeZone)
        val utcOffsetHours = timeZone.offsetAt(noonInstant).totalSeconds / 3600.0

        val lngHour = longitude / 15.0
        val t = dayOfYear + ((18.0 - lngHour) / 24.0)

        // Sun's mean anomaly
        val m = (0.9856 * t) - 3.289

        // Sun's true longitude
        var l = m + (1.916 * sin(deg2rad(m))) + (0.020 * sin(2.0 * deg2rad(m))) + 282.634
        l = normalizeDegrees(l)

        // Sun's right ascension
        var ra = rad2deg(atan2(0.91764 * sin(deg2rad(l)), cos(deg2rad(l))))
        ra = normalizeDegrees(ra)

        // Right ascension value needs to be in the same quadrant as L
        val lQuadrant = floor(l / 90.0) * 90.0
        val raQuadrant = floor(ra / 90.0) * 90.0
        ra += (lQuadrant - raQuadrant)
        ra /= 15.0

        // Sun's declination
        val sinDec = 0.39782 * sin(deg2rad(l))
        val cosDec = cos(asin(sinDec))

        // Official sunset zenith = 90.8333 degrees
        val cosH = (cos(deg2rad(90.8333)) - (sinDec * sin(deg2rad(latitude)))) /
            (cosDec * cos(deg2rad(latitude)))

        if (cosH > 1.0 || cosH < -1.0) {
            return null // Polar day or polar night
        }

        // Sunset hour angle (in degrees, then hours)
        val h = rad2deg(acos(cosH)) / 15.0

        // Local mean time of setting
        val localMeanTime = h + ra - (0.06571 * t) - 6.622

        // UTC time
        var utcHours = (localMeanTime - lngHour) % 24.0
        if (utcHours < 0) utcHours += 24.0

        // Local time
        var localHours = (utcHours + utcOffsetHours) % 24.0
        if (localHours < 0) localHours += 24.0

        val totalMinutes = (localHours * 60.0).roundToInt().coerceIn(0, 1439)
        return (totalMinutes / 60) to (totalMinutes % 60)
    }

    private fun deg2rad(deg: Double): Double = deg * PI / 180.0
    private fun rad2deg(rad: Double): Double = rad * 180.0 / PI

    private fun normalizeDegrees(angle: Double): Double {
        var result = angle % 360.0
        if (result < 0) result += 360.0
        return result
    }
}
