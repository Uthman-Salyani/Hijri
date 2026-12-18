package com.example.hijricalendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hijricalendar.data.HijriCalendarCalculator
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.data.IslamicEvents
import com.example.hijricalendar.platform.PlatformDateFormatter
import com.example.hijricalendar.ui.theme.LocalHijriColors
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

@Composable
fun MonthGridView(
    currentHijriDate: HijriDate?,
    todayGregorian: LocalDate,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current
    val initialHijri = remember(currentHijriDate, todayGregorian) {
        currentHijriDate ?: HijriCalendarCalculator.gregorianToTabularHijri(todayGregorian)
    }

    var displayMonth by remember { mutableStateOf(initialHijri.month) }
    var displayYear by remember { mutableStateOf(initialHijri.year) }
    var selectedDay by remember { mutableStateOf(initialHijri.day) }

    LaunchedEffect(currentHijriDate) {
        if (currentHijriDate != null) {
            displayMonth = currentHijriDate.month
            displayYear = currentHijriDate.year
            selectedDay = currentHijriDate.day
        }
    }

    val isViewingCurrentMonth = currentHijriDate != null &&
        displayMonth == currentHijriDate.month &&
        displayYear == currentHijriDate.year

    val monthLength = remember(displayMonth, displayYear, isViewingCurrentMonth, currentHijriDate) {
        val base = HijriCalendarCalculator.tabularMonthLength(displayMonth, displayYear)
        if (isViewingCurrentMonth && currentHijriDate?.day == 30) 30 else base
    }

    val dayOneGregorian = remember(displayMonth, displayYear, currentHijriDate, todayGregorian) {
        HijriCalendarCalculator.gregorianForDayInMonth(
            targetDay = 1,
            targetMonth = displayMonth,
            targetYear = displayYear,
            currentHijriDate = currentHijriDate,
            todayGregorian = todayGregorian,
        )
    }

    // Sun = 0, Mon = 1, ..., Fri = 5, Sat = 6
    val leadingEmptyCells = remember(dayOneGregorian) {
        when (dayOneGregorian.dayOfWeek) {
            DayOfWeek.SUNDAY -> 0
            DayOfWeek.MONDAY -> 1
            DayOfWeek.TUESDAY -> 2
            DayOfWeek.WEDNESDAY -> 3
            DayOfWeek.THURSDAY -> 4
            DayOfWeek.FRIDAY -> 5
            DayOfWeek.SATURDAY -> 6
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, hijriColors.cardBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Month Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            val prev = HijriDate(1, displayMonth, displayYear).previousMonthStart()
                            displayMonth = prev.month
                            displayYear = prev.year
                            selectedDay = 1
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous Hijri Month",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${HijriMonths.englishName(displayMonth)} $displayYear A.H",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = HijriMonths.arabicName(displayMonth),
                            style = MaterialTheme.typography.bodyMedium,
                            color = hijriColors.goldText,
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = HijriDate(1, displayMonth, displayYear).nextMonthStart()
                            displayMonth = next.month
                            displayYear = next.year
                            selectedDay = 1
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next Hijri Month",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (!isViewingCurrentMonth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            onClick = {
                                displayMonth = initialHijri.month
                                displayYear = initialHijri.year
                                selectedDay = initialHijri.day
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Jump to Today")
                        }
                    }
                } else {
                    Spacer(Modifier.height(6.dp))
                }

                // Weekday headers
                val weekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEachIndexed { index, label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (index == 5) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (index == 5) MaterialTheme.colorScheme.primary else hijriColors.mutedText,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 7-column calendar cells
                val totalCells = leadingEmptyCells + monthLength
                val rowCount = (totalCells + 6) / 7

                for (row in 0 until rowCount) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - leadingEmptyCells + 1
                            if (dayNumber in 1..monthLength) {
                                val cellHijri = HijriDate(dayNumber, displayMonth, displayYear)
                                val cellGregorian = dayOneGregorian.plus(dayNumber - 1, DateTimeUnit.DAY)
                                val isToday = isViewingCurrentMonth && dayNumber == currentHijriDate?.day
                                val isSelected = dayNumber == selectedDay
                                val isFriday = cellGregorian.dayOfWeek == DayOfWeek.FRIDAY
                                val isWhiteDay = IslamicEvents.isWhiteDay(dayNumber) &&
                                    !(displayMonth == 12 && dayNumber == 13)
                                val events = IslamicEvents.eventsForDate(cellHijri)
                                    .filter { it.category != IslamicEvents.EventCategory.WHITE_DAYS }

                                DayGridCell(
                                    hijriDay = dayNumber,
                                    gregorianDate = cellGregorian,
                                    isToday = isToday,
                                    isSelected = isSelected,
                                    isFriday = isFriday,
                                    isWhiteDay = isWhiteDay,
                                    hasMajorEvent = events.isNotEmpty(),
                                    onClick = { selectedDay = dayNumber },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Legend row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    LegendChip(color = MaterialTheme.colorScheme.primary, label = "Today")
                    LegendChip(color = hijriColors.softGreenBg, label = "Jumu'ah", borderColor = MaterialTheme.colorScheme.primary)
                    LegendChip(color = hijriColors.softGoldBg, label = "White Days", borderColor = hijriColors.goldBorder)
                    LegendChip(color = hijriColors.goldAccent, label = "Observance")
                }
            }
        }

        // Selected Day Detail Card
        val clampedSelectedDay = selectedDay.coerceIn(1, monthLength)
        val selectedHijri = HijriDate(clampedSelectedDay, displayMonth, displayYear)
        val selectedGregorian = dayOneGregorian.plus(clampedSelectedDay - 1, DateTimeUnit.DAY)
        val selectedEvents = IslamicEvents.eventsForDate(selectedHijri)

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, hijriColors.cardBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = selectedHijri.fullEnglishLabel(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = PlatformDateFormatter.formatWeekdayAndDate(selectedGregorian) +
                                if (selectedGregorian.dayOfWeek == DayOfWeek.FRIDAY) " • Jumu'ah" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = hijriColors.mutedText,
                        )
                    }
                    Text(
                        text = "${HijriMonths.toArabicNumerals(clampedSelectedDay)} ${HijriMonths.arabicName(displayMonth)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = hijriColors.goldText,
                    )
                }

                Text(
                    text = "Lunar Phase: ${lunarPhaseLabel(clampedSelectedDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (selectedEvents.isNotEmpty()) {
                    selectedEvents.forEach { event ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = hijriColors.softGoldBg,
                            border = BorderStroke(1.dp, hijriColors.goldBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = event.arabicTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = hijriColors.goldText,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = event.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Month Highlights Card
        val highlights = remember(displayMonth) { IslamicEvents.monthHighlights(displayMonth) }
        if (highlights.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, hijriColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${HijriMonths.englishName(displayMonth)} Observances",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    highlights.forEach { (day, event) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$day ${HijriMonths.shortEnglishName(displayMonth)} — ${event.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = event.arabicTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = hijriColors.goldText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGridCell(
    hijriDay: Int,
    gregorianDate: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    isWhiteDay: Boolean,
    hasMajorEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current

    val bgColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        isWhiteDay -> hijriColors.softGoldBg
        isFriday -> hijriColors.softGreenBg.copy(alpha = 0.7f)
        else -> Color.Transparent
    }

    val borderStroke = when {
        isSelected && !isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(1.5.dp, hijriColors.goldAccent)
        isWhiteDay -> BorderStroke(0.8.dp, hijriColors.goldBorder)
        else -> null
    }

    val dayTextColor = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isToday) Color.White.copy(alpha = 0.85f) else hijriColors.mutedText

    Box(
        modifier = modifier
            .aspectRatio(0.90f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (borderStroke != null) Modifier.border(borderStroke, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = hijriDay.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp,
                ),
                color = dayTextColor,
            )
            Text(
                text = "${gregorianDate.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = subTextColor,
            )
            if (hasMajorEvent) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isToday) hijriColors.goldAccent else hijriColors.goldText),
                )
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    borderColor: Color? = null,
) {
    val hijriColors = LocalHijriColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape)
                    else Modifier
                ),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = hijriColors.mutedText,
        )
    }
}
