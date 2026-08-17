package com.example.data.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WeatherReport(
    val location: LocationInfo,
    val current: CurrentWeather,
    val hourlyForecast: List<HourlyItem>,
    val dailyForecast: List<DailyItem>,
    val historicalTrends: List<HourlyTrendItem>,
    val activeAlerts: List<SevereAlert>,
    val isOfflineCached: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

data class LocationInfo(
    val name: String,
    val country: String? = null,
    val state: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false,
    val isFavorite: Boolean = false
)

data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Double,
    val windGustsKmh: Double,
    val precipitationMm: Double,
    val pressureHpa: Double,
    val uvIndex: Double,
    val cloudCover: Int,
    val weatherCode: Int,
    val conditionTitle: String,
    val conditionDescription: String,
    val iconEmoji: String,
    val isDay: Boolean,
    val sunrise: String,
    val sunset: String
)

data class HourlyItem(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val humidity: Int,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val iconEmoji: String,
    val windSpeedKmh: Double,
    val uvIndex: Double
)

data class DailyItem(
    val dateIso: String,
    val dayLabel: String,
    val maxTempC: Double,
    val minTempC: Double,
    val weatherCode: Int,
    val conditionTitle: String,
    val iconEmoji: String,
    val precipitationSumMm: Double,
    val precipitationProbabilityMax: Int,
    val maxWindSpeedKmh: Double,
    val uvIndexMax: Double,
    val sunrise: String,
    val sunset: String
)

data class HourlyTrendItem(
    val timestampIso: String,
    val label: String,
    val temperatureC: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val isForecast: Boolean
)

data class SevereAlert(
    val id: String,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val triggerValue: String,
    val thresholdValue: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class AlertSeverity {
    INFO, WARNING, SEVERE, EXTREME
}

enum class TemperatureUnit {
    CELSIUS, FAHRENHEIT
}

enum class WindSpeedUnit {
    KMH, MPH
}

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

data class AlertThresholds(
    val extremeHeatThresholdC: Double = 35.0,
    val extremeColdThresholdC: Double = 0.0,
    val galeWindThresholdKmh: Double = 45.0,
    val heavyRainThresholdMm: Double = 25.0,
    val extremeUvThreshold: Double = 8.0,
    val pushNotificationsEnabled: Boolean = true,
    val severeOnly: Boolean = true,
    val tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindSpeedUnit = WindSpeedUnit.KMH,
    val themeMode: ThemeMode = ThemeMode.DARK
)

object WeatherCodeMapper {
    fun getWeatherDetails(code: Int, isDay: Boolean = true): WeatherCodeInfo {
        return when (code) {
            0 -> WeatherCodeInfo("Clear Sky", "Sunny, cloudless conditions", if (isDay) "☀️" else "🌙")
            1 -> WeatherCodeInfo("Mainly Clear", "Mostly clear skies with gentle breeze", if (isDay) "🌤️" else "🌑")
            2 -> WeatherCodeInfo("Partly Cloudy", "Scattered clouds across the sky", if (isDay) "⛅" else "☁️")
            3 -> WeatherCodeInfo("Overcast", "Dense cloud cover with low sunlight", "☁️")
            45 -> WeatherCodeInfo("Fog", "Reduced visibility with dense fog", "🌫️")
            48 -> WeatherCodeInfo("Depositing Rime Fog", "Freezing fog and icy air", "🌫️")
            51 -> WeatherCodeInfo("Light Drizzle", "Gentle light drizzle", "🌦️")
            53 -> WeatherCodeInfo("Moderate Drizzle", "Steady light rain drizzle", "🌧️")
            55 -> WeatherCodeInfo("Dense Drizzle", "Heavy mist and precipitation", "🌧️")
            56, 57 -> WeatherCodeInfo("Freezing Drizzle", "Icy drizzle conditions", "🌧️")
            61 -> WeatherCodeInfo("Slight Rain", "Light rain showers", "🌦️")
            63 -> WeatherCodeInfo("Moderate Rain", "Steady rainfall", "🌧️")
            65 -> WeatherCodeInfo("Heavy Rain", "Intense, heavy precipitation", "⛈️")
            66, 67 -> WeatherCodeInfo("Freezing Rain", "Hazardous freezing rainfall", "🌨️")
            71 -> WeatherCodeInfo("Slight Snow", "Light drifting snowfall", "🌨️")
            73 -> WeatherCodeInfo("Moderate Snow", "Steady snowfall and accumulation", "❄️")
            75 -> WeatherCodeInfo("Heavy Snow", "Blizzard conditions and heavy snow", "❄️")
            77 -> WeatherCodeInfo("Snow Grains", "Fine frozen snow pellets", "❄️")
            80, 81 -> WeatherCodeInfo("Rain Showers", "Passing rainfall bursts", "🌦️")
            82 -> WeatherCodeInfo("Violent Showers", "Sudden torrential downpour", "⛈️")
            85, 86 -> WeatherCodeInfo("Snow Showers", "Heavy drifting snow bursts", "🌨️")
            95 -> WeatherCodeInfo("Thunderstorm", "Active lightning and thunder", "⚡")
            96, 99 -> WeatherCodeInfo("Severe Thunderstorm", "Severe thunderstorm with hail", "⛈️⚡")
            else -> WeatherCodeInfo("Partly Cloudy", "Mild weather conditions", "⛅")
        }
    }
}

data class WeatherCodeInfo(
    val title: String,
    val description: String,
    val emoji: String
)
