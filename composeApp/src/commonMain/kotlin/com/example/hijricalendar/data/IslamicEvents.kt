package com.example.hijricalendar.data

/**
 * Key Islamic dates, observances, and White Days (Ayyam al-Bid) metadata.
 */
object IslamicEvents {

    enum class EventCategory {
        MAJOR_EID,
        FASTING_SUNNAH,
        SACRED_OBSERVANCE,
        WHITE_DAYS,
    }

    data class IslamicEvent(
        val title: String,
        val arabicTitle: String,
        val description: String,
        val category: EventCategory,
    )

    fun isWhiteDay(day: Int): Boolean = day in 13..15

    fun eventsForDate(date: HijriDate): List<IslamicEvent> {
        val events = mutableListOf<IslamicEvent>()

        when (date.month) {
            1 -> when (date.day) {
                1 -> events += IslamicEvent(
                    title = "Islamic New Year",
                    arabicTitle = "رأس السنة الهجرية",
                    description = "First day of Muharram (${date.year} A.H).",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
                9 -> events += IslamicEvent(
                    title = "Tasu'a",
                    arabicTitle = "تاسوعاء",
                    description = "Recommended Sunnah fast paired with Ashura.",
                    category = EventCategory.FASTING_SUNNAH,
                )
                10 -> events += IslamicEvent(
                    title = "Day of Ashura",
                    arabicTitle = "يوم عاشوراء",
                    description = "10th of Muharram — strongly recommended Sunnah fast.",
                    category = EventCategory.FASTING_SUNNAH,
                )
            }
            3 -> if (date.day == 12) {
                events += IslamicEvent(
                    title = "12 Rabi' al-Awwal",
                    arabicTitle = "١٢ ربيع الأول",
                    description = "Traditional date commemorating the birth of Prophet Muhammad ﷺ.",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
            }
            7 -> if (date.day == 27) {
                events += IslamicEvent(
                    title = "Al-Isra' wal-Mi'raj",
                    arabicTitle = "الإسراء والمعراج",
                    description = "Commemoration of the Night Journey and Ascension.",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
            }
            8 -> if (date.day == 15) {
                events += IslamicEvent(
                    title = "Mid-Sha'ban",
                    arabicTitle = "ليلة النصف من شعبان",
                    description = "15th of Sha'ban — preparing spiritually for Ramadan.",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
            }
            9 -> {
                if (date.day == 1) {
                    events += IslamicEvent(
                        title = "Start of Ramadan",
                        arabicTitle = "بداية رمضان",
                        description = "First day of the blessed month of fasting.",
                        category = EventCategory.SACRED_OBSERVANCE,
                    )
                }
                if (date.day == 27) {
                    events += IslamicEvent(
                        title = "Laylat al-Qadr (27th Night)",
                        arabicTitle = "ليلة القدر",
                        description = "One of the odd nights sought for the Night of Decree.",
                        category = EventCategory.SACRED_OBSERVANCE,
                    )
                } else if (date.day >= 21) {
                    events += IslamicEvent(
                        title = "Last 10 Nights of Ramadan",
                        arabicTitle = "العشر الأواخر",
                        description = "Seek Laylat al-Qadr in the odd nights.",
                        category = EventCategory.SACRED_OBSERVANCE,
                    )
                }
            }
            10 -> {
                if (date.day == 1) {
                    events += IslamicEvent(
                        title = "Eid al-Fitr",
                        arabicTitle = "عيد الفطر",
                        description = "Celebration marking the completion of Ramadan.",
                        category = EventCategory.MAJOR_EID,
                    )
                }
                if (date.day in 2..7) {
                    events += IslamicEvent(
                        title = "Six Days of Shawwal",
                        arabicTitle = "ست من شوال",
                        description = "Recommended six days of fasting in Shawwal.",
                        category = EventCategory.FASTING_SUNNAH,
                    )
                }
            }
            12 -> when (date.day) {
                in 1..8 -> events += IslamicEvent(
                    title = "First 10 Days of Dhu al-Hijjah",
                    arabicTitle = "عشر ذي الحجة",
                    description = "Most virtuous days of the year for righteous deeds.",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
                9 -> events += IslamicEvent(
                    title = "Day of Arafah",
                    arabicTitle = "يوم عرفة",
                    description = "9th of Dhu al-Hijjah — pinnacle of Hajj & Sunnah fast for non-pilgrims.",
                    category = EventCategory.FASTING_SUNNAH,
                )
                10 -> events += IslamicEvent(
                    title = "Eid al-Adha",
                    arabicTitle = "عيد الأضحى",
                    description = "Festival of Sacrifice on the 10th of Dhu al-Hijjah.",
                    category = EventCategory.MAJOR_EID,
                )
                in 11..13 -> events += IslamicEvent(
                    title = "Days of Tashriq",
                    arabicTitle = "أيام التشريق",
                    description = "Days of remembrance and celebration following Eid al-Adha.",
                    category = EventCategory.SACRED_OBSERVANCE,
                )
            }
        }

        // Exclude 13th of Dhu al-Hijjah from fasting White Days since Tashriq fasting is prohibited.
        if (isWhiteDay(date.day) && !(date.month == 12 && date.day == 13)) {
            events += IslamicEvent(
                title = "Ayyam al-Bid (White Day)",
                arabicTitle = "الأيام البيض",
                description = "Recommended Sunnah fast on the 13th, 14th, and 15th of the lunar month.",
                category = EventCategory.WHITE_DAYS,
            )
        }

        return events
    }

    /**
     * Returns notable fixed observances for a given Hijri [month] (for the monthly overview list).
     */
    fun monthHighlights(month: Int): List<Pair<Int, IslamicEvent>> {
        val list = mutableListOf<Pair<Int, IslamicEvent>>()
        for (day in 1..30) {
            val dayEvents = eventsForDate(HijriDate(day, month, 1447))
                .filter { it.category != EventCategory.WHITE_DAYS }
            for (event in dayEvents) {
                if (list.none { it.second.title == event.title }) {
                    list += day to event
                }
            }
        }
        return list
    }
}
