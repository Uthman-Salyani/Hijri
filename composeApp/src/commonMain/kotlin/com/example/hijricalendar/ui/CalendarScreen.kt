package com.example.hijricalendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.platform.PlatformDateFormatter
import com.example.hijricalendar.platform.PlatformPermissionHandler
import com.example.hijricalendar.ui.theme.LocalHijriColors
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek

private enum class CalendarTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Today),
    MONTH("Month", Icons.Rounded.CalendarViewMonth),
    CONVERTER("Converter", Icons.Rounded.SwapHoriz),
}

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = viewModel { CalendarViewModel() },
) {
    val uiState by viewModel.uiState.collectAsState()
    val hijriColors = LocalHijriColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(CalendarTab.TODAY) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Refresh Hijri state and permissions automatically whenever the app resumes.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
        viewModel.refreshPermissions()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Standalone Header
            CalendarHeader(
                onOpenSettings = { showSettingsSheet = true },
            )

            // Compact Top Section Switcher (replaces legacy multi-module bottom bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(hijriColors.footerBackground)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CalendarTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeTab = tab },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else hijriColors.mutedText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary else hijriColors.mutedText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                CalendarTab.TODAY -> {
                    // Android 14+ Exact Alarm / Notification Permission Alerts
                    if (!uiState.permissionStatus.exactAlarmsGranted) {
                        PermissionWarningBanner(
                            icon = Icons.Rounded.AlarmOn,
                            title = "Exact sunset alarms are disabled",
                            body = "Android 14+ restricts exact alarms by default. Falling back to inexact alarms until granted.",
                            actionLabel = "Allow Exact Alarms",
                            onAction = {
                                PlatformPermissionHandler.openExactAlarmSettings()
                                viewModel.refreshPermissions()
                            },
                        )
                    }
                    if (!uiState.permissionStatus.notificationsGranted) {
                        PermissionWarningBanner(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Notifications are disabled",
                            body = "Enable notifications to receive 29th-day moon-sighting reminders at sunset.",
                            actionLabel = "Enable",
                            onAction = {
                                PlatformPermissionHandler.requestNotificationPermission()
                                viewModel.refreshPermissions()
                            },
                        )
                    }

                    // Emerald Hero Date Card
                    HeroHijriCard(
                        uiState = uiState,
                        onConfirmDay30 = {
                            if (viewModel.confirmDay30()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Confirmed 30th day of the month.")
                                }
                            }
                        },
                        onConfirmNewMonth = {
                            if (viewModel.confirmNewMonth()) {
                                val next = uiState.currentDate?.nextMonthStart()
                                val label = next?.fullEnglishLabel() ?: "new month"
                                scope.launch {
                                    snackbarHostState.showSnackbar("New month started: $label")
                                }
                            }
                        },
                    )

                    // Today's Observances / Jumu'ah / Lunar Phase strip
                    if (uiState.currentDate != null &&
                        (uiState.todayEvents.isNotEmpty() || uiState.todayGregorian.dayOfWeek == DayOfWeek.FRIDAY)
                    ) {
                        TodayHighlightsCard(
                            currentDate = uiState.currentDate!!,
                            isFriday = uiState.todayGregorian.dayOfWeek == DayOfWeek.FRIDAY,
                            events = uiState.todayEvents,
                        )
                    }

                    // Manual Date Card
                    SetHijriDateCard(
                        currentDate = uiState.currentDate,
                        onSubmitDate = { day, month, year ->
                            val saved = viewModel.setManualDate(day, month, year)
                            if (saved) {
                                val formatted = HijriDate(day, month, year).fullEnglishLabel()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Hijri date updated to $formatted")
                                }
                            }
                            saved
                        },
                    )

                    // Daily Update Time (Sunset) Card
                    SunsetTimeCard(
                        currentSunset = uiState.sunsetTime,
                        autoSunsetEnabled = uiState.calendarState.autoSunsetEnabled,
                        locationName = uiState.calendarState.locationName,
                        onSubmitSunset = { hour24, minute ->
                            val saved = viewModel.setSunsetTime(hour24, minute)
                            if (saved) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Sunset alarm set for ${format12HourTime(hour24, minute)}"
                                    )
                                }
                            }
                            saved
                        },
                        onOpenAutoSunsetSettings = { showSettingsSheet = true },
                    )
                }

                CalendarTab.MONTH -> {
                    MonthGridView(
                        currentHijriDate = uiState.currentDate,
                        todayGregorian = uiState.todayGregorian,
                    )
                }

                CalendarTab.CONVERTER -> {
                    DateConverterView(
                        todayGregorian = uiState.todayGregorian,
                    )
                }
            }

            // Astronomical Note Footer
            AstronomicalDisclaimerFooter()
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            uiState = uiState,
            onDismiss = { showSettingsSheet = false },
            onSaveAutoSunset = { enabled, locationName, lat, lon ->
                viewModel.setAutoSunset(enabled, locationName, lat, lon)
                scope.launch {
                    val msg = if (enabled) {
                        "Auto-sunset enabled for ${locationName ?: "location"}"
                    } else {
                        "Manual sunset mode active"
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            },
            onToggleHighReliabilityAlarm = { enabled ->
                viewModel.setHighReliabilityAlarm(enabled)
            },
            onToggleEventReminders = { enabled ->
                viewModel.setEventRemindersEnabled(enabled)
            },
            onPermissionsActioned = {
                viewModel.refreshPermissions()
            },
        )
    }
}

@Composable
private fun CalendarHeader(
    onOpenSettings: () -> Unit,
) {
    val hijriColors = LocalHijriColors.current
    Box(
        modifier = Modifier.fillMaxWidth(),
    ) {
        MosqueSkylineWatermark(
            color = hijriColors.goldBorder.copy(alpha = 0.24f),
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .align(Alignment.BottomCenter),
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, hijriColors.cardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSettings),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Calendar and Alarm Settings",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // Decorative gold diamond divider matching mockup
            Canvas(
                modifier = Modifier
                    .width(120.dp)
                    .height(14.dp)
                    .padding(vertical = 4.dp),
            ) {
                val y = size.height / 2f
                val diamondX = size.width * 0.36f
                drawLine(
                    color = hijriColors.goldBorder,
                    start = Offset(0f, y),
                    end = Offset(diamondX - 7f, y),
                    strokeWidth = 2f,
                )
                val diamond = Path().apply {
                    moveTo(diamondX, y - 5f)
                    lineTo(diamondX + 5f, y)
                    lineTo(diamondX, y + 5f)
                    lineTo(diamondX - 5f, y)
                    close()
                }
                drawPath(path = diamond, color = hijriColors.goldAccent)
                drawLine(
                    color = hijriColors.goldBorder,
                    start = Offset(diamondX + 7f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f,
                )
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Stay connected to important Islamic dates.",
                style = MaterialTheme.typography.bodyMedium,
                color = hijriColors.mutedText,
            )
        }
    }
}

@Composable
private fun HeroHijriCard(
    uiState: CalendarUiState,
    onConfirmDay30: () -> Unit,
    onConfirmNewMonth: () -> Unit,
) {
    val hijriColors = LocalHijriColors.current
    val currentDate = uiState.currentDate

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = hijriColors.heroStart),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(hijriColors.heroStart, hijriColors.heroEnd),
                    )
                ),
        ) {
            MosqueSkylineWatermark(
                color = Color.White.copy(alpha = 0.06f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.BottomCenter),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top Row: Crescent Moon + Arabic Month & Arabic-Indic Day
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        LunarPhaseIllustration(
                            day = currentDate?.day ?: 1,
                            modifier = Modifier.size(64.dp),
                        )
                        if (currentDate != null) {
                            Text(
                                text = lunarPhaseLabel(currentDate.day),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (currentDate != null) {
                                HijriMonths.arabicName(currentDate.month)
                            } else {
                                "التقويم الهجري"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color(0xFFF7F2E7),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (currentDate != null) {
                                HijriMonths.toArabicNumerals(currentDate.day)
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = hijriColors.goldAccent,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Today's Date is:",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = hijriColors.goldAccent,
                )

                Spacer(Modifier.height(12.dp))

                if (currentDate != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = PlatformDateFormatter.formatLocalDate(uiState.todayGregorian),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        )

                        VerticalDivider(
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp),
                        )

                        Text(
                            text = currentDate.monthAndDayLabel(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        )

                        VerticalDivider(
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp),
                        )

                        Text(
                            text = currentDate.yearLabel(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        )
                    }

                    if (uiState.sunsetTime == null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "Set a sunset time below to enable daily auto-update",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF6EEDB),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No date set yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Today is ${PlatformDateFormatter.formatLocalDate(uiState.todayGregorian)}. Set your Hijri date below to begin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                }

                // Inline 29th-day moon-sighting confirmation banner
                if (uiState.needsConfirmation) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x28C59F4E),
                        border = BorderStroke(1.dp, hijriColors.goldAccent.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "It's the 29th — please observe the moon and confirm:",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color(0xFFFFF7E2),
                                textAlign = TextAlign.Center,
                            )

                            val pendingSince = uiState.pendingSinceTimestamp
                            if (pendingSince != null) {
                                Text(
                                    text = "Pending confirmation since ${PlatformDateFormatter.formatMediumDate(pendingSince)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE9D8AE),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onConfirmDay30,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color(0xFFF6EED9)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFFF6EED9),
                                    ),
                                    contentPadding = PaddingValues(vertical = 10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Confirm 30th", maxLines = 1)
                                }

                                Button(
                                    onClick = onConfirmNewMonth,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = hijriColors.goldAccent,
                                        contentColor = hijriColors.heroEnd,
                                    ),
                                    contentPadding = PaddingValues(vertical = 10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "New Month",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHighlightsCard(
    currentDate: HijriDate,
    isFriday: Boolean,
    events: List<com.example.hijricalendar.data.IslamicEvents.IslamicEvent>,
) {
    val hijriColors = LocalHijriColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = hijriColors.softGoldBg,
        border = BorderStroke(1.dp, hijriColors.goldBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isFriday) {
                Text(
                    text = "Jumu'ah Mubarak — Blessed Friday (${currentDate.monthAndDayLabel()})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            events.forEach { event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = event.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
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

@Composable
private fun PermissionWarningBanner(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val hijriColors = LocalHijriColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = hijriColors.softGoldBg,
        border = BorderStroke(1.dp, hijriColors.goldAccent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AstronomicalDisclaimerFooter() {
    val hijriColors = LocalHijriColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = hijriColors.footerBackground,
        border = BorderStroke(1.dp, hijriColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(hijriColors.goldBorder.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "Astronomical calculation note",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "The Islamic date is based on astronomical calculations and moon sighting, and may vary by location.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            LanternDecoration(modifier = Modifier.size(width = 36.dp, height = 52.dp))
        }
    }
}
