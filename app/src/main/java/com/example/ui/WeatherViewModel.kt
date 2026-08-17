package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlertThresholds
import com.example.data.model.CurrentWeather
import com.example.data.model.LocationInfo
import com.example.data.model.SevereAlert
import com.example.data.model.TemperatureUnit
import com.example.data.model.WeatherReport
import com.example.data.model.WindSpeedUnit
import com.example.data.repository.WeatherRepository
import com.example.notifications.SevereWeatherNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class WeatherNavTab(val title: String, val iconEmoji: String) {
    FORECAST("Forecast", "🌤️"),
    MAP("Map", "🗺️"),
    TRENDS("Trends", "📈"),
    ALERTS("Alerts & Thresholds", "⚠️"),
    LOCATIONS("Locations", "📍")
}

enum class TrendChartMetric(val label: String, val unit: String) {
    TEMPERATURE("Temperature", "°"),
    HUMIDITY("Humidity", "%"),
    WIND_SPEED("Wind Speed", "km/h"),
    PRECIPITATION("Precipitation", "mm")
}

data class WeatherUiState(
    val isLoading: Boolean = true,
    val selectedLocation: LocationInfo = LocationInfo("New York", "United States", "New York", 40.7128, -74.0060, isCurrentLocation = false),
    val report: WeatherReport? = null,
    val errorMessage: String? = null,
    val isOffline: Boolean = false,
    val currentTab: WeatherNavTab = WeatherNavTab.FORECAST,
    val searchQuery: String = "",
    val searchResults: List<LocationInfo> = emptyList(),
    val isSearching: Boolean = false,
    val savedLocations: List<LocationInfo> = emptyList(),
    val settings: AlertThresholds = AlertThresholds(),
    val selectedTrendMetric: TrendChartMetric = TrendChartMetric.TEMPERATURE,
    val mapPoints: List<LocationInfo> = emptyList(),
    val mapWeatherCache: Map<String, CurrentWeather> = emptyMap()
)

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val notificationHelper: SevereWeatherNotificationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState(mapPoints = repository.defaultCities))
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        // Observe saved locations
        viewModelScope.launch {
            repository.getSavedLocationsFlow().collect { saved ->
                _uiState.update { it.copy(savedLocations = saved) }
            }
        }

        // Observe settings
        viewModelScope.launch {
            repository.getAlertSettingsFlow().collect { s ->
                _uiState.update { it.copy(settings = s) }
            }
        }

        // Load initial weather
        loadWeather(_uiState.value.selectedLocation)
        preloadMapPointsWeather()
    }

    fun selectTab(tab: WeatherNavTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setTrendMetric(metric: TrendChartMetric) {
        _uiState.update { it.copy(selectedTrendMetric = metric) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.length >= 2) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSearching = true) }
                val results = repository.searchLocations(query)
                _uiState.update { it.copy(searchResults = results, isSearching = false) }
            }
        } else {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
        }
    }

    fun loadWeather(location: LocationInfo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selectedLocation = location, errorMessage = null) }
            val result = repository.fetchWeather(location)
            result.onSuccess { rep ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        report = rep,
                        isOffline = rep.isOfflineCached,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Failed to fetch forecast. Check network connection."
                    )
                }
            }
        }
    }

    fun setNearMeLocation(lat: Double, lon: Double, locationName: String = "My Location") {
        val nearMe = LocationInfo(
            name = locationName,
            country = "Current Location",
            state = null,
            latitude = lat,
            longitude = lon,
            isCurrentLocation = true
        )
        loadWeather(nearMe)
    }

    fun toggleSaveLocation(location: LocationInfo) {
        viewModelScope.launch {
            val isAlreadySaved = _uiState.value.savedLocations.any {
                it.latitude == location.latitude && it.longitude == location.longitude
            }
            if (isAlreadySaved) {
                repository.removeLocation(location.latitude, location.longitude)
            } else {
                repository.saveLocation(location)
            }
        }
    }

    fun updateAlertSettings(newSettings: AlertThresholds) {
        viewModelScope.launch {
            repository.updateAlertSettings(newSettings)
            _uiState.update { it.copy(settings = newSettings) }
        }
    }

    fun testSevereNotification() {
        notificationHelper.showTestNotification()
    }

    private fun preloadMapPointsWeather() {
        viewModelScope.launch {
            val map = mutableMapOf<String, CurrentWeather>()
            for (city in repository.defaultCities) {
                try {
                    val res = repository.fetchWeather(city)
                    res.getOrNull()?.current?.let { curr ->
                        val key = "${city.latitude}_${city.longitude}"
                        map[key] = curr
                    }
                } catch (_: Exception) {}
            }
            _uiState.update { it.copy(mapWeatherCache = map) }
        }
    }

    fun formatTemp(celsius: Double): String {
        val unit = _uiState.value.settings.tempUnit
        return when (unit) {
            TemperatureUnit.CELSIUS -> "%.0f°C".format(Locale.US, celsius)
            TemperatureUnit.FAHRENHEIT -> "%.0f°F".format(Locale.US, (celsius * 9 / 5) + 32)
        }
    }

    fun formatTempShort(celsius: Double): String {
        val unit = _uiState.value.settings.tempUnit
        val value = when (unit) {
            TemperatureUnit.CELSIUS -> celsius
            TemperatureUnit.FAHRENHEIT -> (celsius * 9 / 5) + 32
        }
        return "%.0f°".format(Locale.US, value)
    }

    fun formatWind(kmh: Double): String {
        val unit = _uiState.value.settings.windUnit
        return when (unit) {
            WindSpeedUnit.KMH -> "%.0f km/h".format(Locale.US, kmh)
            WindSpeedUnit.MPH -> "%.0f mph".format(Locale.US, kmh * 0.621371)
        }
    }
}

class WeatherViewModelFactory(
    private val repository: WeatherRepository,
    private val notificationHelper: SevereWeatherNotificationHelper
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return WeatherViewModel(repository, notificationHelper) as T
    }
}
