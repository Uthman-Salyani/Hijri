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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.hijricalendar.data.SunsetCalculator
import com.example.hijricalendar.platform.PlatformPermissionHandler
import com.example.hijricalendar.ui.theme.LocalHijriColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    uiState: CalendarUiState,
    onDismiss: () -> Unit,
    onSaveAutoSunset: (enabled: Boolean, locationName: String?, lat: Double?, lon: Double?) -> Unit,
    onToggleHighReliabilityAlarm: (Boolean) -> Unit,
    onToggleEventReminders: (Boolean) -> Unit,
    onPermissionsActioned: () -> Unit,
) {
    val hijriColors = LocalHijriColors.current
    val calState = uiState.calendarState
    val perms = uiState.permissionStatus

    var autoEnabled by remember(calState.autoSunsetEnabled) {
        mutableStateOf(calState.autoSunsetEnabled)
    }
    var selectedCityName by remember(calState.locationName) {
        mutableStateOf(calState.locationName ?: "Makkah")
    }
    var latText by remember(calState.latitude) {
        mutableStateOf(calState.latitude?.toString() ?: "21.4225")
    }
    var lonText by remember(calState.longitude) {
        mutableStateOf(calState.longitude?.toString() ?: "39.8262")
    }
    var cityDropdownExpanded by remember { mutableStateOf(false) }
    var coordError by remember { mutableStateOf<String?>(null) }

    val previewSunset = remember(latText, lonText, uiState.todayGregorian) {
        val lat = latText.toDoubleOrNull()
        val lon = lonText.toDoubleOrNull()
        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
            SunsetCalculator.calculateSunset(uiState.todayGregorian, lat, lon)
        } else {
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Calendar & Alarm Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            // 1. Offline Auto-Sunset Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = hijriColors.footerBackground.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, hijriColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Calculate Sunset (Offline)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Uses solar position equations so Maghrib updates seasonally without internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = hijriColors.mutedText,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = autoEnabled,
                            onCheckedChange = { autoEnabled = it },
                        )
                    }

                    // City Preset Picker
                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, hijriColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { cityDropdownExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Preset City: $selectedCityName",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = cityDropdownExpanded,
                            onDismissRequest = { cityDropdownExpanded = false },
                        ) {
                            SunsetCalculator.presetCities.forEach { city ->
                                DropdownMenuItem(
                                    text = { Text("${city.name}, ${city.country}") },
                                    onClick = {
                                        selectedCityName = city.name
                                        latText = city.latitude.toString()
                                        lonText = city.longitude.toString()
                                        coordError = null
                                        cityDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it; coordError = null },
                            label = { Text("Latitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { lonText = it; coordError = null },
                            label = { Text("Longitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                PlatformPermissionHandler.requestLocationAndFetchCoordinates { lat, lon ->
                                    if (lat != null && lon != null) {
                                        selectedCityName = "Device Location"
                                        latText = ((lat * 10000).toInt() / 10000.0).toString()
                                        lonText = ((lon * 10000).toInt() / 10000.0).toString()
                                        coordError = null
                                    } else {
                                        coordError = "Location unavailable; pick a city or enter coordinates."
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Use Device GPS")
                        }

                        if (previewSunset != null) {
                            Text(
                                text = "Today: ${format12HourTime(previewSunset.first, previewSunset.second)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = hijriColors.goldText,
                            )
                        }
                    }

                    if (coordError != null) {
                        Text(
                            text = coordError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Button(
                        onClick = {
                            val lat = latText.toDoubleOrNull()
                            val lon = lonText.toDoubleOrNull()
                            if (autoEnabled && (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0)) {
                                coordError = "Enter valid latitude (-90..90) and longitude (-180..180)."
                            } else {
                                onSaveAutoSunset(autoEnabled, selectedCityName, lat, lon)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (autoEnabled) "Apply Auto-Sunset" else "Save Manual Override")
                    }
                }
            }

            HorizontalDivider(color = hijriColors.cardBorder)

            // 2. Alarm Reliability & Permissions
            Text(
                text = "Alarms & Notifications",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "High-Reliability Alarm Mode",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Uses setAlarmClock() on Android to bypass Doze & OEM battery killers (shows a small alarm icon in status bar).",
                        style = MaterialTheme.typography.bodySmall,
                        color = hijriColors.mutedText,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = calState.highReliabilityAlarm,
                    onCheckedChange = onToggleHighReliabilityAlarm,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Islamic Observance Reminders",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Highlight key Hijri dates & moon-sighting confirmations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = hijriColors.mutedText,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = calState.eventRemindersEnabled,
                    onCheckedChange = onToggleEventReminders,
                )
            }

            if (!perms.notificationsGranted) {
                OutlinedButton(
                    onClick = {
                        PlatformPermissionHandler.requestNotificationPermission()
                        onPermissionsActioned()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Grant Notification Permission")
                }
            }

            if (!perms.exactAlarmsGranted) {
                OutlinedButton(
                    onClick = {
                        PlatformPermissionHandler.openExactAlarmSettings()
                        onPermissionsActioned()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Allow Exact Sunset Alarms")
                }
            }

            if (!perms.ignoringBatteryOptimizations) {
                OutlinedButton(
                    onClick = {
                        PlatformPermissionHandler.openBatteryOptimizationSettings()
                        onPermissionsActioned()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Disable Battery Optimization (OEM Fix)")
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
