package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HourlyTrendItem
import com.example.ui.TrendChartMetric
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import java.util.Locale

@Composable
fun TrendsScreen(
    state: WeatherUiState,
    viewModel: WeatherViewModel
) {
    val report = state.report
    val trends = report?.historicalTrends ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("trends_screen_root"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "HISTORICAL WEATHER DATA & TRENDS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Past 3 Days Historical Analysis vs. 7-Day Forecast",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Metric Selector Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("metric_selector_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrendChartMetric.values().forEach { metric ->
                    FilterChip(
                        selected = state.selectedTrendMetric == metric,
                        onClick = { viewModel.setTrendMetric(metric) },
                        label = { Text(metric.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Custom Canvas Line Chart Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                    .testTag("trends_chart_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${state.selectedTrendMetric.label} Trajectory",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Units: ${state.selectedTrendMetric.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChartLegendItem(color = MaterialTheme.colorScheme.onSurfaceVariant, label = "Past History")
                            ChartLegendItem(color = MaterialTheme.colorScheme.primary, label = "Forecast")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Trend Canvas Graph
                    TrendLineCanvas(
                        items = trends,
                        metric = state.selectedTrendMetric,
                        primaryColor = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Time labels under chart
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "3 Days Ago",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Today (Now)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "7 Days Ahead",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Statistical Highlights Grid
        if (trends.isNotEmpty()) {
            val values = trends.map { getMetricValue(it, state.selectedTrendMetric) }
            val minVal = values.minOrNull() ?: 0.0
            val maxVal = values.maxOrNull() ?: 0.0
            val avgVal = values.average()

            item {
                Text(
                    text = "KEY STATISTICAL INSIGHTS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatisticCard(
                        modifier = Modifier.weight(1f),
                        title = "PEAK RECORD",
                        value = "%.1f %s".format(Locale.US, maxVal, state.selectedTrendMetric.unit),
                        subtitle = "Highest reading in timeline",
                        icon = Icons.Default.TrendingUp,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    StatisticCard(
                        modifier = Modifier.weight(1f),
                        title = "MINIMUM RECORD",
                        value = "%.1f %s".format(Locale.US, minVal, state.selectedTrendMetric.unit),
                        subtitle = "Lowest observed in period",
                        icon = Icons.Default.TrendingDown,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatisticCard(
                        modifier = Modifier.weight(1f),
                        title = "PERIOD AVERAGE",
                        value = "%.1f %s".format(Locale.US, avgVal, state.selectedTrendMetric.unit),
                        subtitle = "Mean 10-day span baseline",
                        icon = Icons.Default.Thermostat,
                        color = MaterialTheme.colorScheme.primary
                    )

                    val pastAvg = trends.filter { !it.isForecast }.map { getMetricValue(it, state.selectedTrendMetric) }.average()
                    val forecastAvg = trends.filter { it.isForecast }.map { getMetricValue(it, state.selectedTrendMetric) }.average()
                    val delta = if (!pastAvg.isNaN() && !forecastAvg.isNaN()) forecastAvg - pastAvg else 0.0
                    val deltaSign = if (delta >= 0) "+%.1f".format(delta) else "%.1f".format(delta)

                    StatisticCard(
                        modifier = Modifier.weight(1f),
                        title = "FORECAST SHIFT",
                        value = "$deltaSign ${state.selectedTrendMetric.unit}",
                        subtitle = if (delta >= 0) "Trending higher than past days" else "Trending cooler than past days",
                        icon = if (delta >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        color = if (delta >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun TrendLineCanvas(
    items: List<HourlyTrendItem>,
    metric: TrendChartMetric,
    primaryColor: Color
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No trend data available", style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    val values = items.map { getMetricValue(it, metric) }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val range = if (maxVal == minVal) 1.0 else (maxVal - minVal)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .testTag("trend_canvas")
    ) {
        val w = size.width
        val h = size.height
        val paddingV = 24f
        val chartH = h - (paddingV * 2)

        // Draw horizontal baseline guides
        for (i in 0..4) {
            val y = paddingV + (chartH * (i / 4f))
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        val stepX = w / (items.size - 1).coerceAtLeast(1)
        val points = items.mapIndexed { idx, item ->
            val normY = ((getMetricValue(item, metric) - minVal) / range).toFloat()
            val x = idx * stepX
            val y = h - paddingV - (normY * chartH)
            Offset(x, y)
        }

        // Draw Past vs Forecast Transition Line
        val todayIdx = items.indexOfFirst { it.isForecast }
        if (todayIdx > 0) {
            val splitX = todayIdx * stepX
            drawLine(
                color = Color(0xFFF59E0B).copy(alpha = 0.8f),
                start = Offset(splitX, 0f),
                end = Offset(splitX, h),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }

        // Create Smooth Curve
        val path = Path()
        if (points.isNotEmpty()) {
            path.moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        // Fill under path
        val fillPath = Path().apply {
            addPath(path)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent),
                startY = paddingV,
                endY = h
            )
        )

        // Draw curve outline
        drawPath(
            path = path,
            color = primaryColor,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        // Draw point dots
        points.forEachIndexed { idx, pt ->
            val isForecast = items[idx].isForecast
            drawCircle(
                color = if (isForecast) primaryColor else Color(0xFF94A3B8),
                radius = if (idx == todayIdx) 6f else 4f,
                center = pt
            )
        }
    }
}

@Composable
fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun StatisticCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

private fun getMetricValue(item: HourlyTrendItem, metric: TrendChartMetric): Double {
    return when (metric) {
        TrendChartMetric.TEMPERATURE -> item.temperatureC
        TrendChartMetric.HUMIDITY -> item.humidity.toDouble()
        TrendChartMetric.WIND_SPEED -> item.windSpeedKmh
        TrendChartMetric.PRECIPITATION -> item.precipitationMm
    }
}
