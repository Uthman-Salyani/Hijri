package com.example.hijricalendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.ui.theme.LocalHijriColors

@Composable
fun SetHijriDateCard(
    currentDate: HijriDate?,
    onSubmitDate: (day: Int, month: Int, year: Int) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current
    var dayText by remember { mutableStateOf("") }
    var selectedMonth by remember(currentDate?.month) {
        mutableStateOf(currentDate?.month ?: 1)
    }
    var yearText by remember { mutableStateOf("") }
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val day = dayText.trim().toIntOrNull()
        val year = yearText.trim().toIntOrNull()
        when {
            day == null || day !in 1..30 -> {
                errorMessage = "Enter a valid Hijri day between 1 and 30."
            }
            year == null || year < 1 -> {
                errorMessage = "Enter a valid Hijri year (e.g. ${currentDate?.year ?: 1447})."
            }
            else -> {
                errorMessage = null
                if (onSubmitDate(day, selectedMonth, year)) {
                    dayText = ""
                    yearText = ""
                } else {
                    errorMessage = "Unable to save Hijri date."
                }
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, hijriColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(hijriColors.footerBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Set Hijri Date",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Set Hijri Date",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Manually set the Hijri date",
                        style = MaterialTheme.typography.bodySmall,
                        color = hijriColors.mutedText,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactNumberField(
                    value = dayText,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all { it.isDigit() }) {
                            dayText = input
                            errorMessage = null
                        }
                    },
                    placeholder = "DD",
                    contentDesc = "Hijri Day Input",
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(0.8f),
                )

                Box(modifier = Modifier.weight(1.7f)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = hijriColors.footerBackground.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, hijriColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { monthMenuExpanded = true }
                            .semantics { contentDescription = "Hijri Month Selector" },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$selectedMonth · ${HijriMonths.englishName(selectedMonth)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Choose month",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = monthMenuExpanded,
                        onDismissRequest = { monthMenuExpanded = false },
                    ) {
                        HijriMonths.all.forEach { monthInfo ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${monthInfo.number}. ${monthInfo.english}",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Spacer(Modifier.width(16.dp))
                                        Text(
                                            text = monthInfo.arabic,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = hijriColors.goldText,
                                        )
                                    }
                                },
                                onClick = {
                                    selectedMonth = monthInfo.number
                                    monthMenuExpanded = false
                                    errorMessage = null
                                },
                            )
                        }
                    }
                }

                CompactNumberField(
                    value = yearText,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            yearText = input
                            errorMessage = null
                        }
                    },
                    placeholder = "YYYY",
                    contentDesc = "Hijri Year Input",
                    imeAction = ImeAction.Done,
                    onDone = { submit() },
                    modifier = Modifier.weight(1.0f),
                )
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = hijriColors.cardBorder.copy(alpha = 0.7f))
            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = { submit() },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                contentPadding = PaddingValues(horizontal = 36.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "Submit",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SunsetTimeCard(
    currentSunset: Pair<Int, Int>?,
    autoSunsetEnabled: Boolean,
    locationName: String?,
    onSubmitSunset: (hour24: Int, minute: Int) -> Boolean,
    onOpenAutoSunsetSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current

    var hourText by remember { mutableStateOf("") }
    var minuteText by remember { mutableStateOf("") }
    // Default AM/PM selector to PM (isPm = true) or pre-populate from stored sunset.
    var isPm by remember { mutableStateOf(true) }
    var amPmMenuExpanded by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentSunset) {
        if (currentSunset != null) {
            val h24 = currentSunset.first
            val m = currentSunset.second
            isPm = h24 >= 12
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            hourText = h12.toString()
            minuteText = m.toString().padStart(2, '0')
        } else {
            isPm = true
        }
    }

    fun submitManual() {
        val h12 = hourText.trim().toIntOrNull()
        val m = minuteText.trim().toIntOrNull()
        when {
            h12 == null || h12 !in 1..12 -> {
                errorMessage = "Enter a 12-hour value between 1 and 12."
            }
            m == null || m !in 0..59 -> {
                errorMessage = "Enter minutes between 00 and 59."
            }
            else -> {
                val h24 = when {
                    !isPm && h12 == 12 -> 0
                    isPm && h12 < 12 -> h12 + 12
                    else -> h12
                }
                errorMessage = null
                onSubmitSunset(h24, m)
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, hijriColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(hijriColors.footerBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbTwilight,
                        contentDescription = "Daily Update Time (Sunset)",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Update Time (Sunset)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "The date will automatically update at this time each day",
                        style = MaterialTheme.typography.bodySmall,
                        color = hijriColors.mutedText,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (currentSunset != null) {
                        "Currently: ${format12HourTime(currentSunset.first, currentSunset.second)}"
                    } else {
                        "Currently: Not configured"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = hijriColors.goldText,
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (autoSunsetEnabled) hijriColors.softGreenBg else hijriColors.softGoldBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenAutoSunsetSettings() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Auto-Sunset Location",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (autoSunsetEnabled && !locationName.isNullOrBlank()) {
                                "Auto: $locationName"
                            } else {
                                "Auto-Sunset"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactNumberField(
                    value = hourText,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all { it.isDigit() }) {
                            hourText = input
                            errorMessage = null
                        }
                    },
                    placeholder = "HH",
                    contentDesc = "Sunset Hour Input",
                    imeAction = ImeAction.Next,
                    modifier = Modifier.width(68.dp),
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                CompactNumberField(
                    value = minuteText,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all { it.isDigit() }) {
                            minuteText = input
                            errorMessage = null
                        }
                    },
                    placeholder = "MM",
                    contentDesc = "Sunset Minute Input",
                    imeAction = ImeAction.Done,
                    onDone = { submitManual() },
                    modifier = Modifier.width(68.dp),
                )

                Spacer(Modifier.width(10.dp))

                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = hijriColors.footerBackground.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, hijriColors.cardBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = 72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { amPmMenuExpanded = true }
                            .semantics { contentDescription = "AM or PM Selector" },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (isPm) "PM" else "AM",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = amPmMenuExpanded,
                        onDismissRequest = { amPmMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("AM") },
                            onClick = {
                                isPm = false
                                amPmMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("PM") },
                            onClick = {
                                isPm = true
                                amPmMenuExpanded = false
                            },
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = hijriColors.softGoldBg,
                    border = BorderStroke(1.dp, hijriColors.goldBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                        .semantics { contentDescription = "Open Material Time Picker" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = "Time Picker",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = hijriColors.cardBorder.copy(alpha = 0.7f))
            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = { submitManual() },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                contentPadding = PaddingValues(horizontal = 36.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "Submit",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }

    if (showTimePicker) {
        val initialHour = currentSunset?.first ?: 18
        val initialMinute = currentSunset?.second ?: 0
        val pickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Sunset Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimePicker = false
                        onSubmitSunset(pickerState.hour, pickerState.minute)
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun CompactNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    contentDesc: String,
    imeAction: ImeAction,
    onDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hijriColors = LocalHijriColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = hijriColors.footerBackground.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, hijriColors.cardBorder),
        modifier = modifier
            .height(48.dp)
            .semantics { contentDescription = contentDesc },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = hijriColors.mutedText.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onDone?.invoke() },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

fun format12HourTime(hour24: Int, minute: Int): String {
    val period = if (hour24 >= 12) "PM" else "AM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "$h12:${minute.toString().padStart(2, '0')} $period"
}
