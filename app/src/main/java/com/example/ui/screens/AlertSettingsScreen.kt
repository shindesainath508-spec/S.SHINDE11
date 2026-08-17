package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlertThresholds
import com.example.data.model.TemperatureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WindSpeedUnit
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import com.example.ui.theme.AlertExtremeRed
import com.example.ui.theme.AlertSevereOrange

@Composable
fun AlertSettingsScreen(
    state: WeatherUiState,
    viewModel: WeatherViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val settings = state.settings
    var testSentNotice by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("settings_screen_root"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "CUSTOM NOTIFICATIONS & ALERT THRESHOLDS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Fine-tune push triggers for extreme and severe situations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Master Notification Toggle Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (settings.pushNotificationsEnabled) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                                contentDescription = "Alerts",
                                tint = if (settings.pushNotificationsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Push Notifications",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (settings.pushNotificationsEnabled) "Live monitoring active" else "Notifications disabled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = settings.pushNotificationsEnabled,
                            onCheckedChange = { isEnabled ->
                                if (isEnabled) onRequestNotificationPermission()
                                viewModel.updateAlertSettings(settings.copy(pushNotificationsEnabled = isEnabled))
                            },
                            modifier = Modifier.testTag("switch_push_notifications")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Severe Situations Only Filter",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Suppress routine showers and notify ONLY when user thresholds are breached",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = settings.severeOnly,
                            onCheckedChange = { isSevereOnly ->
                                viewModel.updateAlertSettings(settings.copy(severeOnly = isSevereOnly))
                            },
                            modifier = Modifier.testTag("switch_severe_only")
                        )
                    }
                }
            }
        }

        // Threshold Sliders Section
        item {
            Text(
                text = "USER-DEFINED ALERT THRESHOLDS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Extreme Heat Threshold
        item {
            ThresholdSliderCard(
                title = "Extreme Heat Advisory Threshold",
                subtitle = "Trigger push alert when temperature exceeds",
                currentValue = "${"%.0f".format(settings.extremeHeatThresholdC)}°C",
                value = settings.extremeHeatThresholdC.toFloat(),
                range = 28f..48f,
                icon = Icons.Default.Thermostat,
                color = AlertExtremeRed,
                onValueChange = { newVal ->
                    viewModel.updateAlertSettings(settings.copy(extremeHeatThresholdC = newVal.toDouble()))
                }
            )
        }

        // Extreme Cold / Freeze Threshold
        item {
            ThresholdSliderCard(
                title = "Freeze / Cold Wave Threshold",
                subtitle = "Trigger alert when temperature drops below",
                currentValue = "${"%.0f".format(settings.extremeColdThresholdC)}°C",
                value = settings.extremeColdThresholdC.toFloat(),
                range = -15f..10f,
                icon = Icons.Default.Thermostat,
                color = Color(0xFF38BDF8),
                onValueChange = { newVal ->
                    viewModel.updateAlertSettings(settings.copy(extremeColdThresholdC = newVal.toDouble()))
                }
            )
        }

        // Gale Force Wind Threshold
        item {
            ThresholdSliderCard(
                title = "Gale Force Wind & Gusts Threshold",
                subtitle = "Trigger warning when wind/gusts exceed",
                currentValue = "${"%.0f".format(settings.galeWindThresholdKmh)} km/h",
                value = settings.galeWindThresholdKmh.toFloat(),
                range = 25f..90f,
                icon = Icons.Default.Air,
                color = AlertSevereOrange,
                onValueChange = { newVal ->
                    viewModel.updateAlertSettings(settings.copy(galeWindThresholdKmh = newVal.toDouble()))
                }
            )
        }

        // Torrential Rainfall Threshold
        item {
            ThresholdSliderCard(
                title = "Heavy Rain & Flood Risk Threshold",
                subtitle = "Trigger alert when precipitation rate exceeds",
                currentValue = "${"%.0f".format(settings.heavyRainThresholdMm)} mm",
                value = settings.heavyRainThresholdMm.toFloat(),
                range = 10f..60f,
                icon = Icons.Default.WaterDrop,
                color = Color(0xFF0284C7),
                onValueChange = { newVal ->
                    viewModel.updateAlertSettings(settings.copy(heavyRainThresholdMm = newVal.toDouble()))
                }
            )
        }

        // Extreme UV Index Threshold
        item {
            ThresholdSliderCard(
                title = "Extreme UV Solar Radiation Threshold",
                subtitle = "Trigger alert when UV index reaches or exceeds",
                currentValue = "UV ${"%.1f".format(settings.extremeUvThreshold)}",
                value = settings.extremeUvThreshold.toFloat(),
                range = 5f..12f,
                icon = Icons.Default.WbSunny,
                color = Color(0xFFF59E0B),
                onValueChange = { newVal ->
                    viewModel.updateAlertSettings(settings.copy(extremeUvThreshold = newVal.toDouble()))
                }
            )
        }

        // Test Notification Action Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "TEST NOTIFICATION CHANNEL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Send a sample severe alert notification to verify device delivery and sound triggers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onRequestNotificationPermission()
                            viewModel.testSevereNotification()
                            testSentNotice = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_test_notification"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = "Test", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (testSentNotice) "Severe Alert Test Sent! ✓" else "Send Test Severe Alert Notification")
                    }
                }
            }
        }

        // Display & Theme Preferences Section
        item {
            Text(
                text = "DISPLAY & THEME PREFERENCES",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Theme Selector (Dark / Light / System)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "App Theme Mode",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Optimized dark mode for enhanced night readability and reduced glare",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionButton(
                            modifier = Modifier.weight(1f),
                            label = "Dark",
                            icon = Icons.Default.DarkMode,
                            isSelected = settings.themeMode == ThemeMode.DARK,
                            onClick = { viewModel.updateAlertSettings(settings.copy(themeMode = ThemeMode.DARK)) }
                        )

                        ThemeOptionButton(
                            modifier = Modifier.weight(1f),
                            label = "Light",
                            icon = Icons.Default.LightMode,
                            isSelected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.updateAlertSettings(settings.copy(themeMode = ThemeMode.LIGHT)) }
                        )

                        ThemeOptionButton(
                            modifier = Modifier.weight(1f),
                            label = "System",
                            icon = Icons.Default.Brightness4,
                            isSelected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.updateAlertSettings(settings.copy(themeMode = ThemeMode.SYSTEM)) }
                        )
                    }
                }
            }
        }

        // Units Selector (Celsius / Fahrenheit, km/h / mph)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Measurement Units",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Temperature Unit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UnitSelectChip(
                                label = "°C",
                                isSelected = settings.tempUnit == TemperatureUnit.CELSIUS,
                                onClick = { viewModel.updateAlertSettings(settings.copy(tempUnit = TemperatureUnit.CELSIUS)) }
                            )
                            UnitSelectChip(
                                label = "°F",
                                isSelected = settings.tempUnit == TemperatureUnit.FAHRENHEIT,
                                onClick = { viewModel.updateAlertSettings(settings.copy(tempUnit = TemperatureUnit.FAHRENHEIT)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wind Speed Unit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UnitSelectChip(
                                label = "km/h",
                                isSelected = settings.windUnit == WindSpeedUnit.KMH,
                                onClick = { viewModel.updateAlertSettings(settings.copy(windUnit = WindSpeedUnit.KMH)) }
                            )
                            UnitSelectChip(
                                label = "mph",
                                isSelected = settings.windUnit == WindSpeedUnit.MPH,
                                onClick = { viewModel.updateAlertSettings(settings.copy(windUnit = WindSpeedUnit.MPH)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ThresholdSliderCard(
    title: String,
    subtitle: String,
    currentValue: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    icon: ImageVector,
    color: Color,
    onValueChange: (Float) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = currentValue,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = color,
                    activeTrackColor = color,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ThemeOptionButton(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(
                width = 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp)
            ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun UnitSelectChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.border(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            shape = RoundedCornerShape(10.dp)
        ),
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
