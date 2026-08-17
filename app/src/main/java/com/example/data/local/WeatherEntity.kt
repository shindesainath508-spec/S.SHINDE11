package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
    @PrimaryKey val locationKey: String, // e.g. "lat_lon"
    val locationName: String,
    val country: String?,
    val state: String?,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean,
    val weatherJson: String, // Full cached JSON response
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val country: String?,
    val state: String?,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false,
    val isFavorite: Boolean = true,
    val addedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_settings")
data class AlertSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val extremeHeatThresholdC: Double = 35.0,
    val extremeColdThresholdC: Double = 0.0,
    val galeWindThresholdKmh: Double = 45.0,
    val heavyRainThresholdMm: Double = 25.0,
    val extremeUvThreshold: Double = 8.0,
    val pushNotificationsEnabled: Boolean = true,
    val severeOnly: Boolean = true,
    val tempUnit: String = "CELSIUS",
    val windUnit: String = "KMH",
    val themeMode: String = "DARK"
)

@Entity(tableName = "severe_alerts_history")
data class SevereAlertEntity(
    @PrimaryKey val id: String,
    val locationName: String,
    val title: String,
    val description: String,
    val severity: String,
    val triggerValue: String,
    val thresholdValue: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isDismissed: Boolean = false
)
