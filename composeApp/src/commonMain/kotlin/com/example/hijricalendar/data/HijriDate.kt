package com.example.hijricalendar.data

/**
 * Represents a Hijri (Islamic lunar) calendar date.
 *
 * @property day Day of the Hijri month (1..30).
 * @property month Hijri month number (1..12, where 1 = Muharram, 12 = Dhu al-Hijjah).
 * @property year Hijri year (A.H.).
 */
data class HijriDate(
    val day: Int,
    val month: Int,
    val year: Int,
) {
    /** Returns true when [day], [month], and [year] are within valid Hijri calendar bounds. */
    fun isValid(): Boolean = day in 1..30 && month in 1..12 && year >= 1

    /** Returns day 1 of the following Hijri month, wrapping month 12 to month 1 of [year] + 1. */
    fun nextMonthStart(): HijriDate =
        if (month >= 12) {
            HijriDate(day = 1, month = 1, year = year + 1)
        } else {
            HijriDate(day = 1, month = month + 1, year = year)
        }

    /** Returns day 1 of the previous Hijri month, wrapping month 1 to month 12 of [year] - 1. */
    fun previousMonthStart(): HijriDate =
        if (month <= 1) {
            HijriDate(day = 1, month = 12, year = (year - 1).coerceAtLeast(1))
        } else {
            HijriDate(day = 1, month = month - 1, year = year)
        }

    /** Formats as "Rajab 15". */
    fun monthAndDayLabel(): String = "${HijriMonths.englishName(month)} $day"

    /** Formats as "15 Rajab 1447 A.H". */
    fun fullEnglishLabel(): String = "$day ${HijriMonths.englishName(month)} $year A.H"

    /** Formats year as "1447 A.H". */
    fun yearLabel(): String = "$year A.H"
}
