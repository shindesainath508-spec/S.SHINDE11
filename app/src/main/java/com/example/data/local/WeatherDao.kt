package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    // Cached Weather
    @Query("SELECT * FROM cached_weather WHERE locationKey = :key LIMIT 1")
    suspend fun getCachedWeatherByKey(key: String): CachedWeatherEntity?

    @Query("SELECT * FROM cached_weather ORDER BY lastUpdated DESC LIMIT 1")
    fun getLatestCachedWeather(): Flow<CachedWeatherEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedWeather(entity: CachedWeatherEntity)

    // Saved Locations
    @Query("SELECT * FROM saved_locations ORDER BY isCurrentLocation DESC, addedTimestamp ASC")
    fun getAllSavedLocations(): Flow<List<SavedLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedLocation(location: SavedLocationEntity): Long

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteSavedLocationById(id: Long)

    @Query("DELETE FROM saved_locations WHERE latitude = :lat AND longitude = :lon")
    suspend fun deleteSavedLocationByCoords(lat: Double, lon: Double)

    @Query("SELECT * FROM saved_locations WHERE latitude = :lat AND longitude = :lon LIMIT 1")
    suspend fun findSavedLocation(lat: Double, lon: Double): SavedLocationEntity?

    // Settings
    @Query("SELECT * FROM alert_settings WHERE id = 1 LIMIT 1")
    fun getAlertSettingsFlow(): Flow<AlertSettingsEntity?>

    @Query("SELECT * FROM alert_settings WHERE id = 1 LIMIT 1")
    suspend fun getAlertSettings(): AlertSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAlertSettings(settings: AlertSettingsEntity)

    // Severe Alerts History
    @Query("SELECT * FROM severe_alerts_history WHERE isDismissed = 0 ORDER BY timestamp DESC")
    fun getActiveAlerts(): Flow<List<SevereAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: SevereAlertEntity)

    @Query("UPDATE severe_alerts_history SET isDismissed = 1 WHERE id = :id")
    suspend fun dismissAlert(id: String)

    @Query("DELETE FROM severe_alerts_history")
    suspend fun clearAlertHistory()
}
