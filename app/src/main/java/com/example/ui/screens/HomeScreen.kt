package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlertSeverity
import com.example.data.model.DailyItem
import com.example.data.model.HourlyItem
import com.example.data.model.LocationInfo
import com.example.data.model.WeatherReport
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import com.example.ui.theme.AlertExtremeRed
import com.example.ui.theme.AlertSevereOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: WeatherUiState,
    viewModel: WeatherViewModel,
    onRequestLocation: () -> Unit
) {
    if (state.isLoading && state.report == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("loading_view"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Fetching live forecast data...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val report = state.report
    if (report == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("error_view"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⚠️", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.errorMessage ?: "Unable to load weather",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.loadWeather(state.selectedLocation) },
                    modifier = Modifier.testTag("retry_button")
                ) {
                    Text("Retry")
                }
            }
        }
        return
    }

    val isFavorite = state.savedLocations.any {
        it.latitude == state.selectedLocation.latitude && it.longitude == state.selectedLocation.longitude
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("home_forecast_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            // Offline Cache Banner if applicable
            if (state.isOffline) {
                OfflineNoticeBanner(lastUpdated = report.lastUpdated)
            }
        }

        // Location & Header Toolbar
        item {
            LocationHeaderRow(
                location = state.selectedLocation,
                isFavorite = isFavorite,
                onToggleFavorite = { viewModel.toggleSaveLocation(state.selectedLocation) },
                onRequestLocation = onRequestLocation,
                onRefresh = { viewModel.loadWeather(state.selectedLocation) }
            )
        }

        // Hero Weather Card
        item {
            HeroWeatherCard(
                report = report,
                formattedTemp = viewModel.formatTemp(report.current.temperatureC),
                formattedFeelsLike = viewModel.formatTemp(report.current.apparentTemperatureC),
                hiLo = "H: ${viewModel.formatTempShort(report.dailyForecast.firstOrNull()?.maxTempC ?: report.current.temperatureC)}  L: ${viewModel.formatTempShort(report.dailyForecast.firstOrNull()?.minTempC ?: report.current.temperatureC)}"
            )
        }

        // Extreme condition alert cards if active
        val extremeAlerts = checkActiveSevereConditions(report, state.settings)
        if (extremeAlerts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    extremeAlerts.forEach { alert ->
                        SevereAlertBannerCard(alert = alert)
                    }
                }
            }
        }

        // Hourly Forecast Strip (24 Hours)
        item {
            Text(
                text = "HOURLY FORECAST (24 HOURS)",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
            HourlyForecastStrip(
                items = report.hourlyForecast,
                viewModel = viewModel
            )
        }

        // 7-Day Forecast Section
        item {
            Text(
                text = "7-DAY FORECAST",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
        }

        items(report.dailyForecast) { dailyItem ->
            DailyForecastExpandableCard(
                item = dailyItem,
                viewModel = viewModel
            )
        }

        // Weather Details & Gauges Grid
        item {
            Text(
                text = "WEATHER METRICS & CONDITIONS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            WeatherMetricsGrid(report = report, viewModel = viewModel)
        }

        // Sunrise & Sunset Arc Card
        item {
            SunriseSunsetCard(
                sunrise = report.current.sunrise,
                sunset = report.current.sunset
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LocationHeaderRow(
    location: LocationInfo,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onRequestLocation: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("location_header_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (location.isCurrentLocation) Icons.Default.MyLocation else Icons.Default.LocationOn,
                contentDescription = "Location",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = location.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (!location.country.isNullOrBlank()) {
                    Text(
                        text = if (location.state != null) "${location.state}, ${location.country}" else location.country,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRequestLocation,
                modifier = Modifier.testTag("btn_my_location")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Near Me GPS",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("btn_favorite")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("btn_refresh")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HeroWeatherCard(
    report: WeatherReport,
    formattedTemp: String,
    formattedFeelsLike: String,
    hiLo: String
) {
    val current = report.current

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .testTag("hero_weather_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimalist Weather Emoji Icon
            Text(
                text = current.iconEmoji,
                fontSize = 54.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            // Current Temperature with Clean Minimalist Display Typography
            Text(
                text = formattedTemp,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = 60.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Condition Title
            Text(
                text = current.conditionTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = current.conditionDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Hi/Lo & Feels like minimalist pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hiLo,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "•",
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Feels like $formattedFeelsLike",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HourlyForecastStrip(
    items: List<HourlyItem>,
    viewModel: WeatherViewModel
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hourly_forecast_strip"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items) { item ->
            HourlyItemCard(item = item, viewModel = viewModel)
        }
    }
}

@Composable
fun HourlyItemCard(
    item: HourlyItem,
    viewModel: WeatherViewModel
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .width(82.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 12.dp, horizontal = 8.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.hourLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = item.iconEmoji,
                fontSize = 22.sp
            )

            Text(
                text = viewModel.formatTempShort(item.temperatureC),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.precipitationProbability > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "💧",
                        fontSize = 10.sp
                    )
                    Text(
                        text = "${item.precipitationProbability}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Text(
                    text = "${item.humidity}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun DailyForecastExpandableCard(
    item: DailyItem,
    viewModel: WeatherViewModel
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .animateContentSize()
            .testTag("daily_item_${item.dayLabel}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Day name & emoji
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.width(130.dp)
                ) {
                    Text(
                        text = item.iconEmoji,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Column {
                        Text(
                            text = item.dayLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.conditionTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                // Rain chance indicator
                if (item.precipitationProbabilityMax > 15) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("💧", fontSize = 11.sp)
                        Text(
                            text = "${item.precipitationProbabilityMax}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }

                // Temp High / Low
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = viewModel.formatTempShort(item.maxTempC),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = viewModel.formatTempShort(item.minTempC),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expanded details
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpandedDetailChip(label = "Rain Total", value = "%.1f mm".format(item.precipitationSumMm))
                        ExpandedDetailChip(label = "Max Wind", value = viewModel.formatWind(item.maxWindSpeedKmh))
                        ExpandedDetailChip(label = "UV Max", value = "%.1f".format(item.uvIndexMax))
                        ExpandedDetailChip(label = "Sunrise/Set", value = "${item.sunrise} / ${item.sunset}")
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandedDetailChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun WeatherMetricsGrid(report: WeatherReport, viewModel: WeatherViewModel) {
    val current = report.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                title = "HUMIDITY",
                value = "${current.humidity}%",
                subtitle = getHumidityStatus(current.humidity),
                icon = Icons.Default.WaterDrop,
                progress = (current.humidity / 100f).coerceIn(0f, 1f)
            )

            MetricCard(
                modifier = Modifier.weight(1f),
                title = "WIND SPEED",
                value = viewModel.formatWind(current.windSpeedKmh),
                subtitle = "Gusts: ${viewModel.formatWind(current.windGustsKmh)}",
                icon = Icons.Default.Air,
                progress = (current.windSpeedKmh / 100.0).coerceIn(0.0, 1.0).toFloat()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                title = "UV INDEX",
                value = "%.1f".format(current.uvIndex),
                subtitle = getUvIndexStatus(current.uvIndex),
                icon = Icons.Default.WbSunny,
                progress = (current.uvIndex / 11.0).coerceIn(0.0, 1.0).toFloat()
            )

            MetricCard(
                modifier = Modifier.weight(1f),
                title = "PRESSURE",
                value = "%.0f hPa".format(current.pressureHpa),
                subtitle = if (current.pressureHpa > 1013) "High (Calm)" else "Low (Storm Risk)",
                icon = Icons.Default.Compress,
                progress = ((current.pressureHpa - 950.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
            )
        }
    }
}

@Composable
fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    progress: Float
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SunriseSunsetCard(sunrise: String, sunset: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌅", fontSize = 26.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SUNRISE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sunrise,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌇", fontSize = 26.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SUNSET",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sunset,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SevereAlertBannerCard(alert: AlertItemPreview) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alert.isExtreme) AlertExtremeRed.copy(alpha = 0.12f) else AlertSevereOrange.copy(alpha = 0.12f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (alert.isExtreme) AlertExtremeRed.copy(alpha = 0.45f) else AlertSevereOrange.copy(alpha = 0.45f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (alert.isExtreme) "🚨" else "⚠️", fontSize = 22.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (alert.isExtreme) AlertExtremeRed else AlertSevereOrange
                )
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun OfflineNoticeBanner(lastUpdated: Long) {
    val dateStr = try {
        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(lastUpdated))
    } catch (e: Exception) { "Recent" }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📶", fontSize = 15.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Offline Mode • Showing cached forecast from $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

data class AlertItemPreview(
    val title: String,
    val message: String,
    val isExtreme: Boolean
)

fun checkActiveSevereConditions(report: WeatherReport, settings: com.example.data.model.AlertThresholds): List<AlertItemPreview> {
    val alerts = mutableListOf<AlertItemPreview>()
    val current = report.current

    if (current.temperatureC >= settings.extremeHeatThresholdC) {
        alerts.add(
            AlertItemPreview(
                title = "Extreme Heat Advisory (≥ ${settings.extremeHeatThresholdC}°C)",
                message = "Current reading: ${"%.1f".format(current.temperatureC)}°C. High temperature threshold breached.",
                isExtreme = true
            )
        )
    }

    if (current.temperatureC <= settings.extremeColdThresholdC) {
        alerts.add(
            AlertItemPreview(
                title = "Freeze Warning (≤ ${settings.extremeColdThresholdC}°C)",
                message = "Current reading: ${"%.1f".format(current.temperatureC)}°C. Severe frost conditions in effect.",
                isExtreme = true
            )
        )
    }

    val maxWind = maxOf(current.windSpeedKmh, current.windGustsKmh)
    if (maxWind >= settings.galeWindThresholdKmh) {
        alerts.add(
            AlertItemPreview(
                title = "High Wind Advisory (≥ ${settings.galeWindThresholdKmh} km/h)",
                message = "Wind gusts reaching ${"%.0f".format(maxWind)} km/h. Secure loose outdoor objects.",
                isExtreme = false
            )
        )
    }

    if (current.precipitationMm >= settings.heavyRainThresholdMm) {
        alerts.add(
            AlertItemPreview(
                title = "Heavy Precipitation Risk (≥ ${settings.heavyRainThresholdMm} mm)",
                message = "Rain rate: ${"%.1f".format(current.precipitationMm)} mm. Watch for localized water accumulation.",
                isExtreme = false
            )
        )
    }

    if (current.weatherCode in listOf(95, 96, 99)) {
        alerts.add(
            AlertItemPreview(
                title = "Active Severe Thunderstorm",
                message = "Lightning strikes and rapid squalls reported in this zone.",
                isExtreme = true
            )
        )
    }

    return alerts
}

fun getHeroCardGradient(code: Int, isDay: Boolean): Brush {
    return when {
        !isDay -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155)))
        code in listOf(0, 1) -> Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFFF59E0B)))
        code in listOf(2, 3) -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF3B82F6), Color(0xFF64748B)))
        code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF0284C7)))
        code in listOf(71, 73, 75, 77, 85, 86) -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0284C7), Color(0xFFE2E8F0)))
        code in listOf(95, 96, 99) -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF7C3AED)))
        else -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF0284C7)))
    }
}

fun getHumidityStatus(h: Int): String {
    return when {
        h < 30 -> "Dry Air"
        h in 30..60 -> "Comfortable"
        h in 61..80 -> "Humid"
        else -> "Very High Moisture"
    }
}

fun getUvIndexStatus(uv: Double): String {
    return when {
        uv < 3 -> "Low (Safe)"
        uv in 3.0..5.9 -> "Moderate"
        uv in 6.0..7.9 -> "High (Wear SPF)"
        uv in 8.0..10.9 -> "Very High (Caution)"
        else -> "Extreme (Seek Shade)"
    }
}
