package com.example.hijricalendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.hijricalendar.data.HijriCalendarCalculator
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.data.IslamicEvents
import com.example.hijricalendar.platform.PlatformDateFormatter
import com.example.hijricalendar.ui.theme.LocalHijriColors
import kotlinx.datetime.LocalDate

private enum class ConverterMode {
    GREGORIAN_TO_HIJRI,
    HIJRI_TO_GREGORIAN,
}

@Composable
fun DateConverterView(
    todayGregorian: LocalDate,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current
    var mode by remember { mutableStateOf(ConverterMode.GREGORIAN_TO_HIJRI) }

    // Gregorian inputs
    var gDayText by remember { mutableStateOf(todayGregorian.dayOfMonth.toString()) }
    var gMonth by remember { mutableStateOf(todayGregorian.monthNumber) }
    var gYearText by remember { mutableStateOf(todayGregorian.year.toString()) }
    var gMonthMenuExpanded by remember { mutableStateOf(false) }

    // Hijri inputs
    val initialTabular = remember(todayGregorian) {
        HijriCalendarCalculator.gregorianToTabularHijri(todayGregorian)
    }
    var hDayText by remember { mutableStateOf(initialTabular.day.toString()) }
    var hMonth by remember { mutableStateOf(initialTabular.month) }
    var hYearText by remember { mutableStateOf(initialTabular.year.toString()) }
    var hMonthMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Disclaimer banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = hijriColors.softGoldBg,
            border = BorderStroke(1.dp, hijriColors.goldBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Astronomical / Tabular Estimate: Conversions use the civil tabular Islamic algorithm and are independent from your active moon-sighting anchor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp),
            )
        }

        // Mode switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterChip(
                selected = mode == ConverterMode.GREGORIAN_TO_HIJRI,
                onClick = { mode = ConverterMode.GREGORIAN_TO_HIJRI },
                label = { Text("Gregorian → Hijri") },
                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = mode == ConverterMode.HIJRI_TO_GREGORIAN,
                onClick = { mode = ConverterMode.HIJRI_TO_GREGORIAN },
                label = { Text("Hijri → Gregorian") },
                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                modifier = Modifier.weight(1f),
            )
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, hijriColors.cardBorder),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (mode == ConverterMode.GREGORIAN_TO_HIJRI) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Gregorian Date",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        TextButton(
                            onClick = {
                                gDayText = todayGregorian.dayOfMonth.toString()
                                gMonth = todayGregorian.monthNumber
                                gYearText = todayGregorian.year.toString()
                            },
                        ) {
                            Text("Use Today")
                        }
                    }

                    val gregorianMonths = listOf(
                        "January", "February", "March", "April", "May", "June",
                        "July", "August", "September", "October", "November", "December"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = gDayText,
                            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) gDayText = it },
                            label = { Text("Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )

                        Box(modifier = Modifier.weight(1.4f)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { gMonthMenuExpanded = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = gregorianMonths[gMonth - 1],
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                }
                            }
                            DropdownMenu(
                                expanded = gMonthMenuExpanded,
                                onDismissRequest = { gMonthMenuExpanded = false },
                            ) {
                                gregorianMonths.forEachIndexed { idx, name ->
                                    DropdownMenuItem(
                                        text = { Text("${idx + 1}. $name") },
                                        onClick = {
                                            gMonth = idx + 1
                                            gMonthMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = gYearText,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) gYearText = it },
                            label = { Text("Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val parsedGregorian = remember(gDayText, gMonth, gYearText) {
                        runCatching {
                            val d = gDayText.toInt()
                            val y = gYearText.toInt()
                            if (y !in 622..3000) null else LocalDate(y, gMonth, d)
                        }.getOrNull()
                    }

                    if (parsedGregorian != null) {
                        val estimatedHijri = HijriCalendarCalculator.gregorianToTabularHijri(parsedGregorian)
                        val events = IslamicEvents.eventsForDate(estimatedHijri)
                            .filter { it.category != IslamicEvents.EventCategory.WHITE_DAYS }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = hijriColors.softGreenBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Estimated Hijri Date",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hijriColors.mutedText,
                                )
                                Text(
                                    text = estimatedHijri.fullEnglishLabel(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${HijriMonths.toArabicNumerals(estimatedHijri.day)} ${HijriMonths.arabicName(estimatedHijri.month)} ${HijriMonths.toArabicNumerals(estimatedHijri.year)} هـ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = hijriColors.goldText,
                                )
                                Text(
                                    text = PlatformDateFormatter.formatWeekdayAndDate(parsedGregorian),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (events.isNotEmpty()) {
                                    Text(
                                        text = "Observance: ${events.joinToString { it.title }}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Enter a valid Gregorian date (year 622–3000).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    Text(
                        text = "Hijri Date",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = hDayText,
                            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) hDayText = it },
                            label = { Text("Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )

                        Box(modifier = Modifier.weight(1.5f)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { hMonthMenuExpanded = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "$hMonth. ${HijriMonths.shortEnglishName(hMonth)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                }
                            }
                            DropdownMenu(
                                expanded = hMonthMenuExpanded,
                                onDismissRequest = { hMonthMenuExpanded = false },
                            ) {
                                HijriMonths.all.forEach { info ->
                                    DropdownMenuItem(
                                        text = {
                                            Row {
                                                Text("${info.number}. ${info.english}")
                                                Spacer(Modifier.width(12.dp))
                                                Text(info.arabic, color = hijriColors.goldText)
                                            }
                                        },
                                        onClick = {
                                            hMonth = info.number
                                            hMonthMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = hYearText,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) hYearText = it },
                            label = { Text("Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val parsedHijri = remember(hDayText, hMonth, hYearText) {
                        val d = hDayText.toIntOrNull()
                        val y = hYearText.toIntOrNull()
                        if (d != null && y != null && d in 1..30 && y in 1..2500) {
                            HijriDate(d, hMonth, y)
                        } else {
                            null
                        }
                    }

                    if (parsedHijri != null) {
                        val estimatedGregorian = HijriCalendarCalculator.tabularHijriToGregorian(parsedHijri)
                        val tabularLen = HijriCalendarCalculator.tabularMonthLength(parsedHijri.month, parsedHijri.year)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = hijriColors.softGreenBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Estimated Gregorian Date",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hijriColors.mutedText,
                                )
                                Text(
                                    text = PlatformDateFormatter.formatWeekdayAndDate(estimatedGregorian),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = PlatformDateFormatter.formatLocalDate(estimatedGregorian),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Tabular ${HijriMonths.englishName(parsedHijri.month)} ${parsedHijri.year} has $tabularLen days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = hijriColors.mutedText,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Enter a valid Hijri day (1–30) and year (1–2500).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
