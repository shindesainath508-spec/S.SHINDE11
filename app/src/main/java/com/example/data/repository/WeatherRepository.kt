package com.example.data.repository

import android.content.Context
import com.example.data.local.AlertSettingsEntity
import com.example.data.local.CachedWeatherEntity
import com.example.data.local.SavedLocationEntity
import com.example.data.local.SevereAlertEntity
import com.example.data.local.WeatherDao
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertThresholds
import com.example.data.model.CurrentWeather
import com.example.data.model.DailyItem
import com.example.data.model.GeocodingResultDto
import com.example.data.model.HourlyItem
import com.example.data.model.HourlyTrendItem
import com.example.data.model.LocationInfo
import com.example.data.model.SevereAlert
import com.example.data.model.TemperatureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherReport
import com.example.data.model.WeatherResponseDto
import com.example.data.model.WindSpeedUnit
import com.example.data.remote.NetworkClient
import com.example.notifications.SevereWeatherNotificationHelper
import com.example.widget.WeatherAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WeatherRepository(
    private val context: Context,
    private val dao: WeatherDao,
    private val notificationHelper: SevereWeatherNotificationHelper
) {
    private val weatherApi = NetworkClient.weatherService
    private val geocodingApi = NetworkClient.geocodingService
    private val moshiAdapter = NetworkClient.getMoshi().adapter(WeatherResponseDto::class.java)

    // Fallback default locations
    val defaultCities = listOf(
        LocationInfo("New York", "United States", "New York", 40.7128, -74.0060),
        LocationInfo("London", "United Kingdom", "England", 51.5074, -0.1278),
        LocationInfo("Tokyo", "Japan", "Tokyo", 35.6762, 139.6503),
        LocationInfo("Paris", "France", "Île-de-France", 48.8566, 2.3522),
        LocationInfo("Sydney", "Australia", "New South Wales", -33.8688, 151.2093),
        LocationInfo("San Francisco", "United States", "California", 37.7749, -122.4194),
        LocationInfo("Mumbai", "India", "Maharashtra", 19.0760, 72.8777),
        LocationInfo("Cairo", "Egypt", "Cairo", 30.0444, 31.2357),
        LocationInfo("Rio de Janeiro", "Brazil", "Rio de Janeiro", -22.9068, -43.1729),
        LocationInfo("Dubai", "United Arab Emirates", "Dubai", 25.2048, 55.2708)
    )

    fun getSavedLocationsFlow(): Flow<List<LocationInfo>> {
        return dao.getAllSavedLocations().map { list ->
            list.map { entity ->
                LocationInfo(
                    name = entity.name,
                    country = entity.country,
                    state = entity.state,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    isCurrentLocation = entity.isCurrentLocation,
                    isFavorite = entity.isFavorite
                )
            }
        }
    }

    suspend fun saveLocation(location: LocationInfo) {
        withContext(Dispatchers.IO) {
            dao.insertSavedLocation(
                SavedLocationEntity(
                    name = location.name,
                    country = location.country,
                    state = location.state,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isCurrentLocation = location.isCurrentLocation,
                    isFavorite = true
                )
            )
        }
    }

    suspend fun removeLocation(latitude: Double, longitude: Double) {
        withContext(Dispatchers.IO) {
            dao.deleteSavedLocationByCoords(latitude, longitude)
        }
    }

    fun getAlertSettingsFlow(): Flow<AlertThresholds> {
        return dao.getAlertSettingsFlow().map { entity ->
            if (entity != null) {
                AlertThresholds(
                    extremeHeatThresholdC = entity.extremeHeatThresholdC,
                    extremeColdThresholdC = entity.extremeColdThresholdC,
                    galeWindThresholdKmh = entity.galeWindThresholdKmh,
                    heavyRainThresholdMm = entity.heavyRainThresholdMm,
                    extremeUvThreshold = entity.extremeUvThreshold,
                    pushNotificationsEnabled = entity.pushNotificationsEnabled,
                    severeOnly = entity.severeOnly,
                    tempUnit = try { TemperatureUnit.valueOf(entity.tempUnit) } catch (e: Exception) { TemperatureUnit.CELSIUS },
                    windUnit = try { WindSpeedUnit.valueOf(entity.windUnit) } catch (e: Exception) { WindSpeedUnit.KMH },
                    themeMode = try { ThemeMode.valueOf(entity.themeMode) } catch (e: Exception) { ThemeMode.DARK }
                )
            } else {
                AlertThresholds()
            }
        }
    }

    suspend fun updateAlertSettings(settings: AlertThresholds) {
        withContext(Dispatchers.IO) {
            dao.saveAlertSettings(
                AlertSettingsEntity(
                    id = 1,
                    extremeHeatThresholdC = settings.extremeHeatThresholdC,
                    extremeColdThresholdC = settings.extremeColdThresholdC,
                    galeWindThresholdKmh = settings.galeWindThresholdKmh,
                    heavyRainThresholdMm = settings.heavyRainThresholdMm,
                    extremeUvThreshold = settings.extremeUvThreshold,
                    pushNotificationsEnabled = settings.pushNotificationsEnabled,
                    severeOnly = settings.severeOnly,
                    tempUnit = settings.tempUnit.name,
                    windUnit = settings.windUnit.name,
                    themeMode = settings.themeMode.name
                )
            )
        }
    }

    suspend fun fetchWeather(location: LocationInfo): Result<WeatherReport> = withContext(Dispatchers.IO) {
        val locationKey = "loc_${"%.3f".format(Locale.US, location.latitude)}_${"%.3f".format(Locale.US, location.longitude)}"
        
        try {
            // Online fetch
            val responseDto = weatherApi.getForecast(
                latitude = location.latitude,
                longitude = location.longitude
            )

            val jsonString = moshiAdapter.toJson(responseDto)

            // Cache to database
            dao.insertCachedWeather(
                CachedWeatherEntity(
                    locationKey = locationKey,
                    locationName = location.name,
                    country = location.country,
                    state = location.state,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isCurrentLocation = location.isCurrentLocation,
                    weatherJson = jsonString,
                    lastUpdated = System.currentTimeMillis()
                )
            )

            // Also cache as active for widget
            dao.insertCachedWeather(
                CachedWeatherEntity(
                    locationKey = "current_active",
                    locationName = location.name,
                    country = location.country,
                    state = location.state,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isCurrentLocation = location.isCurrentLocation,
                    weatherJson = jsonString,
                    lastUpdated = System.currentTimeMillis()
                )
            )

            // Update home widget
            WeatherAppWidgetProvider.updateAllWidgets(context)

            val report = mapDtoToDomain(responseDto, location, isOffline = false)

            // Evaluate severe weather threshold alerts
            val settings = dao.getAlertSettings() ?: AlertSettingsEntity()
            evaluateSevereAlerts(report, settings)

            Result.success(report)
        } catch (e: Exception) {
            // Offline fallback from Room Cache
            val cached = dao.getCachedWeatherByKey(locationKey) 
                ?: dao.getCachedWeatherByKey("current_active")
            
            if (cached != null) {
                try {
                    val dto = moshiAdapter.fromJson(cached.weatherJson)
                    if (dto != null) {
                        val report = mapDtoToDomain(dto, location, isOffline = true, lastUpdated = cached.lastUpdated)
                        return@withContext Result.success(report)
                    }
                } catch (_: Exception) {}
            }
            Result.failure(e)
        }
    }

    private suspend fun evaluateSevereAlerts(report: WeatherReport, settings: AlertSettingsEntity) {
        if (!settings.pushNotificationsEnabled) return

        val alerts = mutableListOf<SevereAlert>()
        val current = report.current

        // 1. Extreme Heat check
        if (current.temperatureC >= settings.extremeHeatThresholdC) {
            alerts.add(
                SevereAlert(
                    id = "heat_${report.location.name}_${LocalDate.now()}",
                    title = "Extreme Heat Advisory",
                    description = "Dangerous high temperatures of ${"%.1f".format(current.temperatureC)}°C detected. Stay hydrated and avoid prolonged outdoor exposure.",
                    severity = AlertSeverity.EXTREME,
                    triggerValue = "${"%.1f".format(current.temperatureC)}°C",
                    thresholdValue = "≥ ${settings.extremeHeatThresholdC}°C"
                )
            )
        }

        // 2. Extreme Cold / Freeze check
        if (current.temperatureC <= settings.extremeColdThresholdC) {
            alerts.add(
                SevereAlert(
                    id = "cold_${report.location.name}_${LocalDate.now()}",
                    title = "Extreme Freeze Warning",
                    description = "Sub-zero temperatures of ${"%.1f".format(current.temperatureC)}°C detected. Risk of frost and icy road conditions.",
                    severity = AlertSeverity.EXTREME,
                    triggerValue = "${"%.1f".format(current.temperatureC)}°C",
                    thresholdValue = "≤ ${settings.extremeColdThresholdC}°C"
                )
            )
        }

        // 3. Gale Wind Speed / Severe Gusts check
        val maxWind = maxOf(current.windSpeedKmh, current.windGustsKmh)
        if (maxWind >= settings.galeWindThresholdKmh) {
            alerts.add(
                SevereAlert(
                    id = "wind_${report.location.name}_${LocalDate.now()}",
                    title = "High Wind / Gale Force Alert",
                    description = "Hazardous wind speeds reach ${"%.0f".format(maxWind)} km/h. Secure loose outdoor objects and exercise caution.",
                    severity = AlertSeverity.SEVERE,
                    triggerValue = "${"%.0f".format(maxWind)} km/h",
                    thresholdValue = "≥ ${settings.galeWindThresholdKmh} km/h"
                )
            )
        }

        // 4. Heavy Rain / Torrential Downpour check
        if (current.precipitationMm >= settings.heavyRainThresholdMm) {
            alerts.add(
                SevereAlert(
                    id = "rain_${report.location.name}_${LocalDate.now()}",
                    title = "Torrential Rainfall & Flood Risk",
                    description = "Intense precipitation rate of ${"%.1f".format(current.precipitationMm)} mm. Potential flash flooding in low-lying zones.",
                    severity = AlertSeverity.SEVERE,
                    triggerValue = "${"%.1f".format(current.precipitationMm)} mm",
                    thresholdValue = "≥ ${settings.heavyRainThresholdMm} mm"
                )
            )
        }

        // 5. Severe Thunderstorm code check (95, 96, 99)
        if (current.weatherCode in listOf(95, 96, 99)) {
            alerts.add(
                SevereAlert(
                    id = "storm_${report.location.name}_${LocalDate.now()}",
                    title = "Severe Thunderstorm Warning",
                    description = "Violent thunderstorm activity with high frequency lightning and potential hail in the area.",
                    severity = AlertSeverity.EXTREME,
                    triggerValue = "Thunderstorm Code ${current.weatherCode}",
                    thresholdValue = "Severe Storm Event"
                )
            )
        }

        // Send push notifications only for severe situation thresholds
        for (alert in alerts) {
            dao.insertAlert(
                SevereAlertEntity(
                    id = alert.id,
                    locationName = report.location.name,
                    title = alert.title,
                    description = alert.description,
                    severity = alert.severity.name,
                    triggerValue = alert.triggerValue,
                    thresholdValue = alert.thresholdValue
                )
            )
            notificationHelper.showSevereWeatherNotification(alert, report.location.name)
        }
    }

    suspend fun searchLocations(query: String): List<LocationInfo> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val response = geocodingApi.searchLocations(query.trim())
            response.results?.map { dto ->
                LocationInfo(
                    name = dto.name,
                    country = dto.country,
                    state = dto.admin1,
                    latitude = dto.latitude,
                    longitude = dto.longitude
                )
            } ?: emptyList()
        } catch (e: Exception) {
            // Filter default cities locally if offline
            defaultCities.filter { it.name.contains(query, ignoreCase = true) || (it.country?.contains(query, ignoreCase = true) == true) }
        }
    }

    private fun mapDtoToDomain(
        dto: WeatherResponseDto,
        location: LocationInfo,
        isOffline: Boolean,
        lastUpdated: Long = System.currentTimeMillis()
    ): WeatherReport {
        val currDto = dto.current
        val isDay = currDto?.isDay != 0
        val code = currDto?.weatherCode ?: 0
        val info = WeatherCodeMapper.getWeatherDetails(code, isDay)

        val dailyDto = dto.daily
        val hourlyDto = dto.hourly

        val sunrise = dailyDto?.sunrise?.firstOrNull()?.let { parseTimeOnly(it) } ?: "06:15 AM"
        val sunset = dailyDto?.sunset?.firstOrNull()?.let { parseTimeOnly(it) } ?: "07:45 PM"

        val current = CurrentWeather(
            temperatureC = currDto?.temperature2m ?: 22.0,
            apparentTemperatureC = currDto?.apparentTemperature ?: (currDto?.temperature2m ?: 22.0),
            humidity = (currDto?.relativeHumidity2m ?: 50.0).toInt(),
            windSpeedKmh = currDto?.windSpeed10m ?: 12.0,
            windDirectionDeg = currDto?.windDirection10m ?: 180.0,
            windGustsKmh = currDto?.windGusts10m ?: 16.0,
            precipitationMm = currDto?.precipitation ?: 0.0,
            pressureHpa = currDto?.surfacePressure ?: currDto?.pressureMsl ?: 1013.25,
            uvIndex = currDto?.uvIndex ?: 4.0,
            cloudCover = currDto?.cloudCover ?: 20,
            weatherCode = code,
            conditionTitle = info.title,
            conditionDescription = info.description,
            iconEmoji = info.emoji,
            isDay = isDay,
            sunrise = sunrise,
            sunset = sunset
        )

        // Hourly forecast (next 24 hours from current index)
        val hourlyList = mutableListOf<HourlyItem>()
        if (hourlyDto?.time != null && hourlyDto.temperature2m != null) {
            val count = minOf(hourlyDto.time.size, hourlyDto.temperature2m.size, 48)
            val nowTimeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00"))
            
            var startIndex = 0
            for (i in 0 until count) {
                if (hourlyDto.time[i] >= nowTimeStr) {
                    startIndex = i
                    break
                }
            }
            if (startIndex == 0 && count > 72) startIndex = 72 // past 3 days offset

            val takeHours = minOf(24, count - startIndex)
            for (i in startIndex until (startIndex + takeHours)) {
                val timeStr = hourlyDto.time[i]
                val hourLabel = formatHourLabel(timeStr)
                val temp = hourlyDto.temperature2m.getOrNull(i) ?: 20.0
                val hum = hourlyDto.relativeHumidity2m?.getOrNull(i)?.toInt() ?: 50
                val pop = hourlyDto.precipitationProbability?.getOrNull(i) ?: 0
                val precip = hourlyDto.precipitation?.getOrNull(i) ?: 0.0
                val hCode = hourlyDto.weatherCode?.getOrNull(i) ?: 0
                val wind = hourlyDto.windSpeed10m?.getOrNull(i) ?: 10.0
                val uv = hourlyDto.uvIndex?.getOrNull(i) ?: 0.0
                val hInfo = WeatherCodeMapper.getWeatherDetails(hCode, isDay = hourLabel.contains("AM") || hourLabel.contains("PM") && (hourLabel.startsWith("1") || hourLabel.startsWith("2") || hourLabel.startsWith("3") || hourLabel.startsWith("4") || hourLabel.startsWith("5") || hourLabel.startsWith("6") || hourLabel.startsWith("12")))

                hourlyList.add(
                    HourlyItem(
                        timeIso = timeStr,
                        hourLabel = hourLabel,
                        temperatureC = temp,
                        humidity = hum,
                        precipitationProbability = pop,
                        precipitationMm = precip,
                        weatherCode = hCode,
                        iconEmoji = hInfo.emoji,
                        windSpeedKmh = wind,
                        uvIndex = uv
                    )
                )
            }
        }

        // Daily 7-day forecast
        val dailyList = mutableListOf<DailyItem>()
        if (dailyDto?.time != null) {
            val dSize = dailyDto.time.size
            for (i in 0 until minOf(dSize, 10)) {
                val dateStr = dailyDto.time[i]
                val dCode = dailyDto.weatherCode?.getOrNull(i) ?: 0
                val dInfo = WeatherCodeMapper.getWeatherDetails(dCode, isDay = true)
                val dayLabel = formatDayLabel(dateStr, i)
                val maxT = dailyDto.temperature2mMax?.getOrNull(i) ?: 24.0
                val minT = dailyDto.temperature2mMin?.getOrNull(i) ?: 15.0
                val precipSum = dailyDto.precipitationSum?.getOrNull(i) ?: 0.0
                val precipProb = dailyDto.precipitationProbabilityMax?.getOrNull(i) ?: 10
                val maxWind = dailyDto.windSpeed10mMax?.getOrNull(i) ?: 15.0
                val uvMax = dailyDto.uvIndexMax?.getOrNull(i) ?: 5.0
                val dSunrise = dailyDto.sunrise?.getOrNull(i)?.let { parseTimeOnly(it) } ?: "06:15 AM"
                val dSunset = dailyDto.sunset?.getOrNull(i)?.let { parseTimeOnly(it) } ?: "07:45 PM"

                dailyList.add(
                    DailyItem(
                        dateIso = dateStr,
                        dayLabel = dayLabel,
                        maxTempC = maxT,
                        minTempC = minT,
                        weatherCode = dCode,
                        conditionTitle = dInfo.title,
                        iconEmoji = dInfo.emoji,
                        precipitationSumMm = precipSum,
                        precipitationProbabilityMax = precipProb,
                        maxWindSpeedKmh = maxWind,
                        uvIndexMax = uvMax,
                        sunrise = dSunrise,
                        sunset = dSunset
                    )
                )
            }
        }

        // Historical + Forecast Trends (past days to forecast)
        val trendList = mutableListOf<HourlyTrendItem>()
        if (hourlyDto?.time != null && hourlyDto.temperature2m != null) {
            val totalPoints = minOf(hourlyDto.time.size, hourlyDto.temperature2m.size)
            // sample every 3 or 4 hours for smooth charts
            val nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00"))
            for (i in 0 until totalPoints step 4) {
                val tIso = hourlyDto.time[i]
                val tVal = hourlyDto.temperature2m.getOrNull(i) ?: 20.0
                val hVal = hourlyDto.relativeHumidity2m?.getOrNull(i)?.toInt() ?: 50
                val wVal = hourlyDto.windSpeed10m?.getOrNull(i) ?: 10.0
                val pVal = hourlyDto.precipitation?.getOrNull(i) ?: 0.0
                val isFuture = tIso >= nowIso

                trendList.add(
                    HourlyTrendItem(
                        timestampIso = tIso,
                        label = formatTrendLabel(tIso),
                        temperatureC = tVal,
                        humidity = hVal,
                        windSpeedKmh = wVal,
                        precipitationMm = pVal,
                        isForecast = isFuture
                    )
                )
            }
        }

        return WeatherReport(
            location = location,
            current = current,
            hourlyForecast = hourlyList,
            dailyForecast = dailyList,
            historicalTrends = trendList,
            activeAlerts = emptyList(),
            isOfflineCached = isOffline,
            lastUpdated = lastUpdated
        )
    }

    private fun parseTimeOnly(iso: String): String {
        return try {
            val timePart = if (iso.contains("T")) iso.substringAfter("T") else iso
            val hour = timePart.substringBefore(":").toInt()
            val min = timePart.substringAfter(":").substring(0, 2)
            val period = if (hour < 12) "AM" else "PM"
            val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
            String.format(Locale.US, "%d:%s %s", displayHour, min, period)
        } catch (e: Exception) {
            iso
        }
    }

    private fun formatHourLabel(iso: String): String {
        return try {
            val timePart = iso.substringAfter("T")
            val hour = timePart.substringBefore(":").toInt()
            val period = if (hour < 12) "AM" else "PM"
            val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
            "$displayHour $period"
        } catch (e: Exception) {
            iso
        }
    }

    private fun formatDayLabel(dateIso: String, index: Int): String {
        return try {
            val date = LocalDate.parse(dateIso.substring(0, 10))
            val today = LocalDate.now()
            when (date) {
                today -> "Today"
                today.plusDays(1) -> "Tomorrow"
                today.minusDays(1) -> "Yesterday"
                else -> date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
            }
        } catch (e: Exception) {
            if (index == 0) "Today" else "Day $index"
        }
    }

    private fun formatTrendLabel(iso: String): String {
        return try {
            val datePart = iso.substring(5, 10) // MM-dd
            val hourPart = iso.substring(11, 13) // HH
            "$datePart ${hourPart}h"
        } catch (e: Exception) {
            iso
        }
    }
}
