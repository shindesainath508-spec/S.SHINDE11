package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrentWeather
import com.example.data.model.LocationInfo
import com.example.ui.WeatherNavTab
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import com.example.ui.theme.AlertExtremeRed
import com.example.ui.theme.AlertSevereOrange

enum class MapLayerType(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    TEMPERATURE("Temperature", Icons.Default.Thermostat),
    WIND("Wind & Gusts", Icons.Default.Air),
    PRECIPITATION("Precipitation", Icons.Default.WaterDrop),
    ALERTS("Severe Warnings", Icons.Default.Warning)
}

@Composable
fun MapScreen(
    state: WeatherUiState,
    viewModel: WeatherViewModel
) {
    var selectedLayer by remember { mutableStateOf(MapLayerType.TEMPERATURE) }
    var selectedCity by remember { mutableStateOf<LocationInfo?>(state.selectedLocation) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("map_screen_root")
    ) {
        // Header & Layer Filter Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "GLOBAL WEATHER RADAR & MAP",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(MapLayerType.values()) { layer ->
                    FilterChip(
                        selected = selectedLayer == layer,
                        onClick = { selectedLayer = layer },
                        label = { Text(layer.label, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = layer.icon,
                                contentDescription = layer.label,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Interactive Canvas Map with Pins
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141318))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 3.5f)
                        offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                        offsetY = (offsetY + pan.y).coerceIn(-400f, 400f)
                    }
                }
                .testTag("map_canvas_container")
        ) {
            // Background Canvas: Grid, Equator, Global Coordinate contours
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Draw atmospheric grid lines
                for (lat in -60..60 step 30) {
                    val y = (h / 2f) - (lat / 90f) * (h / 2.2f) * scale + offsetY
                    drawLine(
                        color = Color(0xFF49454F).copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }
                for (lon in -180..180 step 45) {
                    val x = (w / 2f) + (lon / 180f) * (w / 2.1f) * scale + offsetX
                    drawLine(
                        color = Color(0xFF49454F).copy(alpha = 0.35f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                }

                // Equator line
                val eqY = (h / 2f) + offsetY
                drawLine(
                    color = Color(0xFFD0BCFF).copy(alpha = 0.35f),
                    start = Offset(0f, eqY),
                    end = Offset(w, eqY),
                    strokeWidth = 1.5f
                )

                // Simplified Continents geometric representations
                drawContinentContours(w, h, scale, offsetX, offsetY)
            }

            // Overlay Global Cities Markers
            val allMapLocations = (state.mapPoints + state.savedLocations).distinctBy { "${it.latitude}_${it.longitude}" }

            Box(modifier = Modifier.fillMaxSize()) {
                allMapLocations.forEach { loc ->
                    val cachedWeather = state.mapWeatherCache["${loc.latitude}_${loc.longitude}"]
                    val isSelected = selectedCity?.latitude == loc.latitude && selectedCity?.longitude == loc.longitude

                    MapCityPin(
                        location = loc,
                        weather = cachedWeather,
                        layer = selectedLayer,
                        scale = scale,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        isSelected = isSelected,
                        viewModel = viewModel,
                        onClick = {
                            selectedCity = loc
                        }
                    )
                }
            }

            // Map Controls & Legend Overlay
            Surface(
                color = Color(0xFF1C1B1F).copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Pinch to zoom • Drag to pan",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selected City Quick Forecast Bar
        selectedCity?.let { city ->
            val cityWeather = state.mapWeatherCache["${city.latitude}_${city.longitude}"]
                ?: if (city.latitude == state.report?.location?.latitude) state.report?.current else null

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                    .testTag("selected_city_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (cityWeather != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = cityWeather.iconEmoji,
                                    fontSize = 18.sp
                                )
                            }
                        }
                        Text(
                            text = city.country ?: "Coordinates: ${"%.2f".format(city.latitude)}, ${"%.2f".format(city.longitude)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cityWeather != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${viewModel.formatTemp(cityWeather.temperatureC)} • ${cityWeather.conditionTitle} • Wind ${viewModel.formatWind(cityWeather.windSpeedKmh)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.loadWeather(city)
                            viewModel.selectTab(WeatherNavTab.FORECAST)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("btn_view_full_forecast")
                    ) {
                        Text("View Forecast", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Go",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun MapCityPin(
    location: LocationInfo,
    weather: CurrentWeather?,
    layer: MapLayerType,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    isSelected: Boolean,
    viewModel: WeatherViewModel,
    onClick: () -> Unit
) {
    // Mercator coordinate projection approximation
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        val xNorm = ((location.longitude + 180.0) / 360.0).toFloat().coerceIn(0f, 1f)
        val yNorm = ((90.0 - location.latitude) / 180.0).toFloat().coerceIn(0f, 1f)

        val badgeColor = when (layer) {
            MapLayerType.TEMPERATURE -> {
                val t = weather?.temperatureC ?: 20.0
                when {
                    t >= 32.0 -> Color(0xFFFFB4AB)
                    t >= 24.0 -> Color(0xFFFFDCC1)
                    t >= 10.0 -> Color(0xFFD0BCFF)
                    t >= 0.0 -> Color(0xFFA5C8FF)
                    else -> Color(0xFFCCC2DC)
                }
            }
            MapLayerType.WIND -> {
                val w = weather?.windSpeedKmh ?: 10.0
                if (w > 40.0) AlertExtremeRed else if (w > 25.0) AlertSevereOrange else MaterialTheme.colorScheme.primary
            }
            MapLayerType.PRECIPITATION -> {
                val p = weather?.precipitationMm ?: 0.0
                if (p > 10.0) Color(0xFFA5C8FF) else if (p > 0.0) Color(0xFFD0BCFF) else MaterialTheme.colorScheme.onSurfaceVariant
            }
            MapLayerType.ALERTS -> {
                val isExtreme = (weather?.temperatureC ?: 20.0) >= 35.0 || (weather?.windSpeedKmh ?: 0.0) >= 45.0
                if (isExtreme) AlertExtremeRed else Color(0xFFD0BCFF)
            }
        }

        val displayLabel = when (layer) {
            MapLayerType.TEMPERATURE -> weather?.let { viewModel.formatTempShort(it.temperatureC) } ?: "--°"
            MapLayerType.WIND -> weather?.let { "${"%.0f".format(it.windSpeedKmh)}" } ?: "--"
            MapLayerType.PRECIPITATION -> weather?.let { "${"%.1f".format(it.precipitationMm)}m" } ?: "0m"
            MapLayerType.ALERTS -> weather?.iconEmoji ?: "📍"
        }

        // Relative pin position inside Box
        val leftFraction = (xNorm * scale) + (offsetX / 1000f)
        val topFraction = (yNorm * scale) + (offsetY / 800f)

        if (leftFraction in -0.1f..1.1f && topFraction in -0.1f..1.1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = (leftFraction.coerceIn(0f, 0.9f) * 300).dp,
                        top = (topFraction.coerceIn(0f, 0.85f) * 360).dp
                    )
            ) {
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF2B2930).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = if (isSelected) 4.dp else 1.dp,
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else badgeColor.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onClick() }
                        .testTag("pin_${location.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else badgeColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = location.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 10.sp
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6E1E5)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else badgeColor
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawContinentContours(
    w: Float,
    h: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) {
    val contourColor = Color(0xFF2B2930).copy(alpha = 0.6f)

    // North America simplified contour
    val naPath = Path().apply {
        val cx = (w * 0.25f) * scale + offsetX
        val cy = (h * 0.32f) * scale + offsetY
        moveTo(cx - 50f * scale, cy - 40f * scale)
        lineTo(cx + 40f * scale, cy - 35f * scale)
        lineTo(cx + 30f * scale, cy + 30f * scale)
        lineTo(cx - 20f * scale, cy + 40f * scale)
        lineTo(cx - 45f * scale, cy + 10f * scale)
        close()
    }
    drawPath(naPath, color = contourColor)

    // South America simplified contour
    val saPath = Path().apply {
        val cx = (w * 0.35f) * scale + offsetX
        val cy = (h * 0.65f) * scale + offsetY
        moveTo(cx - 20f * scale, cy - 30f * scale)
        lineTo(cx + 25f * scale, cy - 10f * scale)
        lineTo(cx + 10f * scale, cy + 45f * scale)
        lineTo(cx - 15f * scale, cy + 20f * scale)
        close()
    }
    drawPath(saPath, color = contourColor)

    // Europe & Africa simplified contour
    val euAfPath = Path().apply {
        val cx = (w * 0.52f) * scale + offsetX
        val cy = (h * 0.45f) * scale + offsetY
        moveTo(cx - 25f * scale, cy - 50f * scale)
        lineTo(cx + 30f * scale, cy - 45f * scale)
        lineTo(cx + 35f * scale, cy + 10f * scale)
        lineTo(cx + 15f * scale, cy + 50f * scale)
        lineTo(cx - 25f * scale, cy + 30f * scale)
        lineTo(cx - 20f * scale, cy - 10f * scale)
        close()
    }
    drawPath(euAfPath, color = contourColor)

    // Asia & Australia simplified contour
    val asiaPath = Path().apply {
        val cx = (w * 0.78f) * scale + offsetX
        val cy = (h * 0.42f) * scale + offsetY
        moveTo(cx - 40f * scale, cy - 50f * scale)
        lineTo(cx + 45f * scale, cy - 30f * scale)
        lineTo(cx + 35f * scale, cy + 20f * scale)
        lineTo(cx - 20f * scale, cy + 25f * scale)
        close()
    }
    drawPath(asiaPath, color = contourColor)

    val ausPath = Path().apply {
        val cx = (w * 0.82f) * scale + offsetX
        val cy = (h * 0.72f) * scale + offsetY
        moveTo(cx - 20f * scale, cy - 15f * scale)
        lineTo(cx + 20f * scale, cy - 10f * scale)
        lineTo(cx + 15f * scale, cy + 18f * scale)
        lineTo(cx - 18f * scale, cy + 15f * scale)
        close()
    }
    drawPath(ausPath, color = contourColor)
}
