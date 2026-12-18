package com.example.hijricalendar.data

/**
 * Metadata and formatting helpers for the twelve Islamic (Hijri) months and Arabic-Indic numerals.
 */
object HijriMonths {

    data class MonthInfo(
        val number: Int,
        val english: String,
        val arabic: String,
        val shortEnglish: String,
    )

    val all: List<MonthInfo> = listOf(
        MonthInfo(1, "Muharram", "محرم", "Muh"),
        MonthInfo(2, "Safar", "صفر", "Saf"),
        MonthInfo(3, "Rabi' al-Awwal", "ربيع الأول", "Rab I"),
        MonthInfo(4, "Rabi' al-Thani", "ربيع الآخر", "Rab II"),
        MonthInfo(5, "Jumada al-Awwal", "جمادى الأولى", "Jum I"),
        MonthInfo(6, "Jumada al-Thani", "جمادى الآخرة", "Jum II"),
        MonthInfo(7, "Rajab", "رجب", "Raj"),
        MonthInfo(8, "Sha'ban", "شعبان", "Sha"),
        MonthInfo(9, "Ramadan", "رمضان", "Ram"),
        MonthInfo(10, "Shawwal", "شوال", "Shaw"),
        MonthInfo(11, "Dhu al-Qi'dah", "ذو القعدة", "Dhu Q"),
        MonthInfo(12, "Dhu al-Hijjah", "ذو الحجة", "Dhu H"),
    )

    fun englishName(month: Int): String =
        all.getOrNull(month - 1)?.english ?: "Unknown"

    fun arabicName(month: Int): String =
        all.getOrNull(month - 1)?.arabic ?: ""

    fun shortEnglishName(month: Int): String =
        all.getOrNull(month - 1)?.shortEnglish ?: ""

    private val arabicIndicDigits = charArrayOf(
        '٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'
    )

    /**
     * Converts an integer into Arabic-Indic numerals (e.g., 15 -> "١٥", 29 -> "٢٩").
     */
    fun toArabicNumerals(value: Int): String {
        val raw = value.toString()
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
